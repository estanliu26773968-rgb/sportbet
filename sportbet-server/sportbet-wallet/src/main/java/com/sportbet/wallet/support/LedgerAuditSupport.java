package com.sportbet.wallet.support;

import com.sportbet.common.util.SnowflakeIdGenerator;
import com.sportbet.wallet.domain.vo.LedgerResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 账变审计：ledger 成功后写入 account_change_log，保证资金可追溯。
 */
@Component
public class LedgerAuditSupport {

    private final JdbcTemplate jdbcTemplate;
    private final SnowflakeIdGenerator snowflakeIdGenerator;

    public LedgerAuditSupport(JdbcTemplate jdbcTemplate, SnowflakeIdGenerator snowflakeIdGenerator) {
        this.jdbcTemplate = jdbcTemplate;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
    }

    public void writeAccountChange(Long userId, String username, String changeType, String sourceModule,
                                   BigDecimal amount, BigDecimal beforeBalance, BigDecimal afterBalance,
                                   String relatedOrderNo, String remark) {
        jdbcTemplate.update("""
                INSERT INTO account_change_log
                (id, change_no, user_id, username, change_type, change_status, amount, before_balance,
                 after_balance, currency, source_module, related_order_no, operator_name, remark, created_at)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """,
                snowflakeIdGenerator.nextId(), "ACL" + snowflakeIdGenerator.nextId(),
                userId, username != null ? username : "", changeType, "SUCCESS", amount,
                beforeBalance, afterBalance, "CNY", sourceModule,
                relatedOrderNo != null ? relatedOrderNo : "", "system",
                remark != null ? remark : "", LocalDateTime.now());
    }

    public void writeFromLedgerResult(LedgerResult result, String changeType, String sourceModule, String username) {
        if (result == null) return;
        BigDecimal after = result.getAvailableBalance() != null ? result.getAvailableBalance() : BigDecimal.ZERO;
        BigDecimal amt = result.getAmount() != null ? result.getAmount() : BigDecimal.ZERO;
        BigDecimal before = after.add(amt);
        writeAccountChange(result.getUserId(), username, changeType, sourceModule,
                amt.negate(), before, after, result.getBizOrderNo(), result.getLedgerNo());
    }
}
