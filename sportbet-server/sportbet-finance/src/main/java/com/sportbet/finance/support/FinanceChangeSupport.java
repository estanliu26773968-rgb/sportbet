package com.sportbet.finance.support;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 财务中心账变强一致写入：account_change_log + operation_log（审计日志）。
 * wallet_ledger 由 LedgerService 统一写入。
 */
@Component
public class FinanceChangeSupport {

    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public FinanceChangeSupport(JdbcTemplate jdbcTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void writeAccountChange(Long userId, String username, String changeType, BigDecimal amount,
                                   BigDecimal beforeBalance, BigDecimal afterBalance, String currency,
                                   String relatedOrderNo, Long operatorId, String operatorName, String remark) {
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update("""
                INSERT INTO account_change_log
                (id, change_no, user_id, username, change_type, change_status, amount, before_balance,
                 after_balance, currency, source_module, related_order_no, operator_id, operator_name, remark, created_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """,
                snowflakeIdGenerator.nextId(), "ACL" + snowflakeIdGenerator.nextId(),
                userId, username == null ? "" : username, changeType, "SUCCESS", amount,
                beforeBalance, afterBalance, currency == null ? "CNY" : currency,
                "FINANCE", relatedOrderNo == null ? "" : relatedOrderNo,
                operatorId, operatorName == null ? "" : operatorName,
                remark == null ? "" : remark, now);
    }

    public void writeAuditLog(Long operatorId, String operatorName, String action,
                              String targetId, String detail) {
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update("""
                INSERT INTO operation_log
                (id, operator_id, operator_name, module, action, target_type, target_id, request_params, created_at)
                VALUES (?,?,?,?,?,?,?,?,?)
                """,
                snowflakeIdGenerator.nextId(), operatorId, operatorName == null ? "" : operatorName,
                "FINANCE", action, "ORDER", targetId == null ? "" : targetId,
                detail == null ? "" : detail, now);
    }
}
