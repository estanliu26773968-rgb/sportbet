package com.sportbet.platform.settlement.service.impl;

import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.platform.settlement.domain.vo.SettlementBatchVO;
import com.sportbet.platform.settlement.service.SettlementEngineService;
import com.sportbet.wallet.domain.dto.LedgerCommand;
import com.sportbet.wallet.domain.enums.AccountType;
import com.sportbet.wallet.domain.enums.LedgerBizType;
import com.sportbet.wallet.service.LedgerService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SettlementEngineServiceImpl implements SettlementEngineService {

    private final JdbcTemplate jdbcTemplate;
    private final LedgerService ledgerService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public SettlementEngineServiceImpl(JdbcTemplate jdbcTemplate, LedgerService ledgerService,
                                         SnowflakeIdGenerator snowflakeIdGenerator) {
        this.jdbcTemplate = jdbcTemplate;
        this.ledgerService = ledgerService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SettlementBatchVO runDailySettlement(Long tenantId, String settleType, LocalDate settleDate) {
        long tid = tenantId != null ? tenantId : TenantContext.getTenantId();
        String batchNo = "SB" + settleType + settleDate + snowflakeIdGenerator.nextId();
        Long batchId = snowflakeIdGenerator.nextId();
        jdbcTemplate.update("""
                INSERT INTO settlement_batch
                (id, tenant_id, batch_no, settle_type, settle_date, status, create_time)
                VALUES (?,?,?,?,?,?,?)
                """, batchId, tid, batchNo, settleType, settleDate, "RUNNING", LocalDateTime.now());

        List<Map<String, Object>> pending = loadPendingItems(tid, settleType, settleDate);
        BigDecimal totalAmount = BigDecimal.ZERO;
        int successCount = 0;
        for (Map<String, Object> item : pending) {
            Long userId = ((Number) item.get("user_id")).longValue();
            BigDecimal amount = (BigDecimal) item.get("amount");
            String refOrderNo = String.valueOf(item.get("ref_order_no"));
            try {
                LedgerCommand cmd = buildCommand(settleType, userId, amount, refOrderNo);
                var result = ledgerService.recharge(cmd);
                Long itemId = snowflakeIdGenerator.nextId();
                jdbcTemplate.update("""
                        INSERT INTO settlement_item
                        (id, tenant_id, batch_id, user_id, settle_type, ref_order_no, amount, status, ledger_id, create_time)
                        VALUES (?,?,?,?,?,?,?,?,?,?)
                        """, itemId, tid, batchId, userId, settleType, refOrderNo, amount,
                        "SUCCESS", result.getLedgerId(), LocalDateTime.now());
                totalAmount = totalAmount.add(amount);
                successCount++;
            } catch (Exception ex) {
                jdbcTemplate.update("""
                        INSERT INTO settlement_item
                        (id, tenant_id, batch_id, user_id, settle_type, ref_order_no, amount, status, error_msg, create_time)
                        VALUES (?,?,?,?,?,?,?,?,?,?)
                        """, snowflakeIdGenerator.nextId(), tid, batchId, userId, settleType,
                        refOrderNo, amount, "FAILED", ex.getMessage(), LocalDateTime.now());
            }
        }
        jdbcTemplate.update("""
                UPDATE settlement_batch SET total_count=?, total_amount=?, status=?, finish_time=?
                WHERE id=?
                """, successCount, totalAmount, "DONE", LocalDateTime.now(), batchId);

        SettlementBatchVO vo = new SettlementBatchVO();
        vo.setId(batchId);
        vo.setBatchNo(batchNo);
        vo.setSettleType(settleType);
        vo.setSettleDate(settleDate);
        vo.setTotalCount(successCount);
        vo.setTotalAmount(totalAmount);
        vo.setStatus("DONE");
        vo.setFinishTime(LocalDateTime.now());
        return vo;
    }

    @Override
    public List<SettlementBatchVO> listBatches(Long tenantId, String settleType) {
        long tid = tenantId != null ? tenantId : TenantContext.getTenantId();
        return jdbcTemplate.queryForList("""
                SELECT id, batch_no, settle_type, settle_date, total_count, total_amount, status, finish_time
                FROM settlement_batch WHERE tenant_id = ? AND settle_type = ?
                ORDER BY create_time DESC LIMIT 50
                """, tid, settleType).stream().map(this::mapBatch).collect(Collectors.toList());
    }

    private List<Map<String, Object>> loadPendingItems(long tenantId, String settleType, LocalDate settleDate) {
        return switch (settleType) {
            case "AGENT" -> jdbcTemplate.queryForList("""
                    SELECT user_id, commission_amount AS amount, record_no AS ref_order_no
                    FROM agent_commission_record
                    WHERE status IN ('PENDING_SETTLE', 'PENDING_ISSUE')
                    AND DATE(create_time) <= ?
                    LIMIT 500
                    """, settleDate);
            case "VIP" -> jdbcTemplate.queryForList("""
                    SELECT user_id, reward_amount AS amount, record_no AS ref_order_no
                    FROM vip_reward_record
                    WHERE status = 'PENDING_CLAIM'
                    AND DATE(create_time) <= ?
                    LIMIT 500
                    """, settleDate);
            default -> List.of();
        };
    }

    private LedgerCommand buildCommand(String settleType, Long userId, BigDecimal amount, String refOrderNo) {
        LedgerCommand cmd = new LedgerCommand();
        cmd.setUserId(userId);
        cmd.setAccountType(AccountType.FIAT);
        cmd.setCurrency("CNY");
        cmd.setAmount(amount);
        cmd.setBizOrderNo(refOrderNo);
        cmd.setIdempotentKey("SETTLE:" + settleType + ":" + refOrderNo);
        if ("AGENT".equals(settleType)) {
            cmd.setBizType(LedgerBizType.AGENT_COMMISSION);
        } else if ("VIP".equals(settleType)) {
            cmd.setBizType(LedgerBizType.VIP_REWARD);
        } else {
            cmd.setBizType(LedgerBizType.ACTIVITY_REWARD);
        }
        return cmd;
    }

    private SettlementBatchVO mapBatch(Map<String, Object> row) {
        SettlementBatchVO vo = new SettlementBatchVO();
        vo.setId(((Number) row.get("id")).longValue());
        vo.setBatchNo(String.valueOf(row.get("batch_no")));
        vo.setSettleType(String.valueOf(row.get("settle_type")));
        vo.setSettleDate(((java.sql.Date) row.get("settle_date")).toLocalDate());
        vo.setTotalCount(((Number) row.get("total_count")).intValue());
        vo.setTotalAmount((BigDecimal) row.get("total_amount"));
        vo.setStatus(String.valueOf(row.get("status")));
        if (row.get("finish_time") != null) {
            vo.setFinishTime(((java.sql.Timestamp) row.get("finish_time")).toLocalDateTime());
        }
        return vo;
    }
}
