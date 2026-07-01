package com.sportbet.agent.commission.support;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 写入账变与奖励发放记录（避免 agent↔operation 循环依赖，直接 JDBC 落库）。
 */
@Component
public class CommissionIssueSupport {

    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public CommissionIssueSupport(JdbcTemplate jdbcTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void writeIssueLogs(Long userId, String username, BigDecimal amount, String recordNo,
                               Long operatorId, String operatorName, String levelCode) {
        String issueNo = "ACI" + snowflakeIdGenerator.nextId();
        LocalDateTime now = LocalDateTime.now();

        jdbcTemplate.update("""
                INSERT INTO reward_issue_record
                (id, issue_no, user_id, username, reward_type, reward_amount, status,
                 issuer_id, issuer_name, related_order_no, remark, issued_at, created_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
                """,
                snowflakeIdGenerator.nextId(), issueNo, userId, username, "COMMISSION",
                amount, "ISSUED", operatorId, operatorName == null ? "" : operatorName,
                recordNo, "代理佣金 " + levelCode, now, now);

        jdbcTemplate.update("""
                INSERT INTO account_change_log
                (id, change_no, user_id, username, change_type, change_status, amount, before_balance,
                 after_balance, currency, source_module, related_order_no, operator_id, operator_name, remark, created_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """,
                snowflakeIdGenerator.nextId(), "ACL" + snowflakeIdGenerator.nextId(),
                userId, username, "COMMISSION", "SUCCESS", amount, BigDecimal.ZERO, BigDecimal.ZERO,
                "CNY", "AGENT", issueNo, operatorId, operatorName == null ? "" : operatorName,
                "代理佣金发放 " + levelCode, now);
    }
}
