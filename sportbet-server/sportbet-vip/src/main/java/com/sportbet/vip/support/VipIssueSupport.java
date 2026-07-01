package com.sportbet.vip.support;

import com.sportbet.common.util.SnowflakeIdGenerator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 写入账变与奖励发放记录（避免 vip↔operation 循环依赖）。
 */
@Component
public class VipIssueSupport {

    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public VipIssueSupport(JdbcTemplate jdbcTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void writeIssueLogs(Long userId, String username, BigDecimal amount, String recordNo,
                               Long operatorId, String operatorName, String rewardType) {
        String issueNo = "VRI" + snowflakeIdGenerator.nextId();
        LocalDateTime now = LocalDateTime.now();

        jdbcTemplate.update("""
                INSERT INTO reward_issue_record
                (id, issue_no, user_id, username, reward_type, reward_amount, status,
                 issuer_id, issuer_name, related_order_no, remark, issued_at, created_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
                """,
                snowflakeIdGenerator.nextId(), issueNo, userId, username, "VIP_REWARD",
                amount, "ISSUED", operatorId, operatorName == null ? "" : operatorName,
                recordNo, "VIP礼金 " + rewardType, now, now);

        jdbcTemplate.update("""
                INSERT INTO account_change_log
                (id, change_no, user_id, username, change_type, change_status, amount, before_balance,
                 after_balance, currency, source_module, related_order_no, operator_id, operator_name, remark, created_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """,
                snowflakeIdGenerator.nextId(), "ACL" + snowflakeIdGenerator.nextId(),
                userId, username, "VIP_REWARD", "SUCCESS", amount, BigDecimal.ZERO, BigDecimal.ZERO,
                "CNY", "VIP", issueNo, operatorId, operatorName == null ? "" : operatorName,
                "VIP礼金发放 " + rewardType, now);
    }
}
