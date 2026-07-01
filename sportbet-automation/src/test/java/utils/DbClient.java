package utils;

import client.AuthClient;
import config.TestConfig;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public final class DbClient implements AutoCloseable {

    private final Connection connection;

    public DbClient() {
        try {
            this.connection = DriverManager.getConnection(
                    TestConfig.jdbcUrl(), TestConfig.DB_USER, TestConfig.DB_PASSWORD);
            this.connection.setAutoCommit(true);
        } catch (SQLException ex) {
            throw new IllegalStateException("Cannot connect MySQL " + TestConfig.jdbcUrl(), ex);
        }
    }

    public static DbClient open() {
        return new DbClient();
    }

    public TestUser prepareUser(BigDecimal balance) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String username = "auto_" + suffix;
        String password = "Test123456";
        String phone = "139" + suffix.replaceAll("[^\\d]", "0").substring(0, Math.min(8, suffix.length()));
        AuthClient auth = new AuthClient();
        auth.register(username, password, phone);
        var login = auth.login(username, password);
        long userId = JsonValues.asLong(login.get("userId"));
        creditWallet(userId, balance);
        return new TestUser(userId, username, password, (String) login.get("accessToken"));
    }

    public void creditWallet(long userId, BigDecimal balance) {
        execute("""
                UPDATE wallet_account
                SET available_balance = ?, frozen_balance = 0, updated_at = NOW()
                WHERE user_id = ? AND account_type = 'FIAT' AND currency = 'CNY'
                """, balance, userId);
    }

    public BigDecimal availableBalance(long userId) {
        return queryDecimal("""
                SELECT available_balance FROM wallet_account
                WHERE user_id = ? AND account_type = 'FIAT' AND currency = 'CNY'
                LIMIT 1
                """, userId);
    }

    public MapRow findOrderByNo(String orderNo) {
        return queryRow("""
                SELECT order_no, user_id, round_id, round_no, total_stake, win_amount, net_amount,
                       status, settle_result, settle_areas_json, freeze_ledger_id, settle_ledger_id
                FROM baccarat_bet_order WHERE order_no = ?
                """, orderNo);
    }

    public MapRow findRound(long roundId) {
        return queryRow("""
                SELECT id, table_id, round_no, status, result, banker_point, player_point,
                       banker_pair, player_pair, lucky_six, cards_json
                FROM baccarat_round WHERE id = ?
                """, roundId);
    }

    public int countOutboxFreeze(String orderNo) {
        return queryInt("""
                SELECT COUNT(*) FROM event_outbox
                WHERE aggregate_id = ? AND event_type = 'WALLET_FREEZE'
                """, orderNo);
    }

    public int countOutboxSettle(String orderNo) {
        return queryInt("""
                SELECT COUNT(*) FROM event_outbox
                WHERE aggregate_id = ? AND event_type IN ('WALLET_SETTLE','CASINO_SETTLE')
                """, orderNo);
    }

    public int countOutboxPaymentSuccess(String orderNo) {
        return queryInt("""
                SELECT COUNT(*) FROM event_outbox
                WHERE aggregate_id = ? AND event_type = 'PAYMENT_SUCCESS'
                """, orderNo);
    }

    public int countRechargeOrder(String orderNo) {
        return queryInt("""
                SELECT COUNT(*) FROM recharge_order WHERE order_no = ?
                """, orderNo);
    }

    public int countWithdrawOrder(String orderNo) {
        return queryInt("""
                SELECT COUNT(*) FROM withdraw_order WHERE order_no = ?
                """, orderNo);
    }

    public int countLedgerByOrder(String orderNo, String bizType) {
        return queryInt("""
                SELECT COUNT(*) FROM wallet_ledger
                WHERE biz_order_no = ? AND biz_type = ?
                """, orderNo, bizType);
    }

    public String currentLotteryIssue(String lotteryType) {
        return queryRow("""
                SELECT issue_no FROM lottery_issue
                WHERE lottery_type = ? AND status = 0 AND sale_end > NOW()
                ORDER BY sale_start ASC LIMIT 1
                """, lotteryType).str("issue_no");
    }

    public String ensureOpenLotteryIssue(String lotteryType) {
        String issueNo = currentLotteryIssue(lotteryType);
        if (issueNo != null) {
            execute("""
                    UPDATE lottery_issue
                    SET status = 0, sale_end = DATE_ADD(NOW(), INTERVAL 2 DAY), updated_at = NOW()
                    WHERE lottery_type = ? AND issue_no = ?
                    """, lotteryType, issueNo);
            return issueNo;
        }
        issueNo = "2099001";
        execute("""
                INSERT INTO lottery_issue (id, issue_no, lottery_type, sale_start, sale_end, status, created_at, updated_at)
                VALUES (?, ?, ?, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY), 0, NOW(), NOW())
                ON DUPLICATE KEY UPDATE status = 0, sale_end = DATE_ADD(NOW(), INTERVAL 2 DAY)
                """, 990001L, issueNo, lotteryType);
        return issueNo;
    }

    public void closeLotteryIssue(String lotteryType, String issueNo) {
        execute("""
                UPDATE lottery_issue SET status = 1, sale_end = DATE_SUB(NOW(), INTERVAL 1 HOUR), updated_at = NOW()
                WHERE lottery_type = ? AND issue_no = ?
                """, lotteryType, issueNo);
    }

    public int lotteryOrderStatus(String orderNo) {
        return queryInt("SELECT status FROM lottery_order WHERE order_no = ?", orderNo);
    }

    public int countLotteryBetLines(String orderNo) {
        return queryInt("SELECT COUNT(*) FROM lottery_bet_line WHERE order_no = ?", orderNo);
    }

    public int countLotteryOrdersByKey(long userId, String idempotentKey) {
        return queryInt("""
                SELECT COUNT(*) FROM lottery_order WHERE user_id = ? AND idempotent_key = ?
                """, userId, idempotentKey);
    }

    public int countLotterySettlement(String orderNo) {
        return queryInt("SELECT COUNT(*) FROM lottery_settlement WHERE order_no = ?", orderNo);
    }

    public int countAccountChangeByOrder(String orderNo, String changeType) {
        return queryInt("""
                SELECT COUNT(*) FROM account_change_log
                WHERE related_order_no = ? AND change_type = ?
                """, orderNo, changeType);
    }

    public MapRow findFreezeRecord(String orderNo) {
        return queryRow("""
                SELECT freeze_no, user_id, amount, status, biz_order_no
                FROM wallet_freeze
                WHERE biz_order_no = ?
                ORDER BY id DESC LIMIT 1
                """, orderNo);
    }

    public MapRow findSettleLedger(String orderNo) {
        return queryRow("""
                SELECT id, biz_type, biz_order_no, direction, amount
                FROM wallet_ledger
                WHERE biz_order_no = ? AND biz_type = 'CASINO_SETTLE'
                ORDER BY id DESC LIMIT 1
                """, orderNo);
    }

    public int countOrdersByUserRound(long userId, long roundId) {
        return queryInt("""
                SELECT COUNT(*) FROM baccarat_bet_order WHERE user_id = ? AND round_id = ?
                """, userId, roundId);
    }

    public MapRow queryRow(String sql, Object... params) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return MapRow.from(rs);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Query failed: " + sql, ex);
        }
    }

    public BigDecimal queryDecimal(String sql, Object... params) {
        MapRow row = queryRow(sql, params);
        if (row == null) {
            return BigDecimal.ZERO;
        }
        Object v = row.values().values().iterator().next();
        return v == null ? BigDecimal.ZERO : new BigDecimal(v.toString());
    }

    public int queryInt(String sql, Object... params) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Query failed: " + sql, ex);
        }
    }

    public void execute(String sql, Object... params) {
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            bind(ps, params);
            ps.executeUpdate();
        } catch (SQLException ex) {
            throw new IllegalStateException("Execute failed: " + sql, ex);
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException ignored) {
        }
    }

    public record TestUser(long userId, String username, String password, String token) {
    }

    public static final class MapRow {
        private final java.util.Map<String, Object> values = new java.util.LinkedHashMap<>();

        public static MapRow from(ResultSet rs) throws SQLException {
            MapRow row = new MapRow();
            var meta = rs.getMetaData();
            for (int i = 1; i <= meta.getColumnCount(); i++) {
                row.values.put(meta.getColumnLabel(i), rs.getObject(i));
            }
            return row;
        }

        public java.util.Map<String, Object> values() {
            return values;
        }

        public Object get(String key) {
            return values.get(key);
        }

        public String str(String key) {
            Object v = values.get(key);
            return v == null ? null : v.toString();
        }

        public BigDecimal decimal(String key) {
            Object v = values.get(key);
            return v == null ? null : new BigDecimal(v.toString());
        }

        public int integer(String key) {
            Object v = values.get(key);
            return v == null ? 0 : JsonValues.asInt(v);
        }

        public long longValue(String key) {
            Object v = values.get(key);
            return v == null ? 0L : JsonValues.asLong(v);
        }
    }
}
