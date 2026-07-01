package com.sportbet.wallet.support;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class FundAuditTraceService {

    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public FundAuditTraceService(JdbcTemplate jdbcTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void append(String traceId, Long userId, String orderNo, String bizType, String phase,
                       String refTable, Long refId, String refNo,
                       BigDecimal amount, BigDecimal beforeBal, BigDecimal afterBal, String remark) {
        jdbcTemplate.update("""
                INSERT INTO fund_audit_trace
                (id, trace_id, user_id, order_no, biz_type, phase, ref_table, ref_id, ref_no,
                 amount, before_balance, after_balance, status, remark, create_time)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """,
                snowflakeIdGenerator.nextId(), traceId != null ? traceId : orderNo,
                userId, orderNo != null ? orderNo : "", bizType, phase,
                refTable != null ? refTable : "", refId, refNo != null ? refNo : "",
                amount != null ? amount : BigDecimal.ZERO,
                beforeBal != null ? beforeBal : BigDecimal.ZERO,
                afterBal != null ? afterBal : BigDecimal.ZERO,
                "SUCCESS", remark != null ? remark : "", LocalDateTime.now());
    }

    public List<Map<String, Object>> trace(Long userId, String orderNo) {
        return jdbcTemplate.queryForList("""
                SELECT * FROM fund_audit_trace
                WHERE user_id = ? AND order_no = ?
                ORDER BY create_time ASC
                """, userId, orderNo);
    }
}
