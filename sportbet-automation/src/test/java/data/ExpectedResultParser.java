package data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ExpectedResultParser {

    private static final Pattern ASSIGN = Pattern.compile("([\\w.]+)\\s*=\\s*([^;，,]+)");
    private static final Pattern PAYOUT_AREA = Pattern.compile("([\\w_]+)区?payout\\s*=\\s*([\\d.]+)");
    private static final Pattern CN_PAYOUT = Pattern.compile("(庄|闲|和)区payout\\s*=\\s*([\\d.]+)");
    private static final Pattern CONTAINS = Pattern.compile("(返回|存在|含|为)([A-Z_\\u4e00-\\u9fa5\\d.]+)");

    private ExpectedResultParser() {
    }

    public static ParsedExpected parse(String raw) {
        ParsedExpected expected = new ParsedExpected();
        expected.raw = raw;
        if (raw == null || raw.isBlank()) {
            return expected;
        }
        Matcher payoutMatcher = PAYOUT_AREA.matcher(raw);
        while (payoutMatcher.find()) {
            expected.areaPayouts.put(payoutMatcher.group(1).toUpperCase(), new BigDecimal(payoutMatcher.group(2)));
        }
        Matcher cnPayoutMatcher = CN_PAYOUT.matcher(raw);
        while (cnPayoutMatcher.find()) {
            expected.areaPayouts.put(mapCnArea(cnPayoutMatcher.group(1)), new BigDecimal(cnPayoutMatcher.group(2)));
        }
        Matcher assignMatcher = ASSIGN.matcher(raw);
        while (assignMatcher.find()) {
            String key = assignMatcher.group(1).trim();
            String value = assignMatcher.group(2).trim().replaceAll("\\(.*", "").trim();
            expected.assignments.put(key, value);
            if (key.endsWith(".result") || "result".equals(key)) {
                expected.roundResult = value;
            }
            switch (key) {
                case "result" -> expected.roundResult = value;
                case "settleResult" -> expected.settleResult = value;
                case "netAmount" -> expected.netAmount = decimal(value);
                case "totalPayout" -> expected.totalPayout = decimal(value);
                case "totalStake" -> expected.totalStake = decimal(value);
                case "win_amount", "winAmount" -> expected.winAmount = decimal(value);
                case "payout" -> expected.payout = decimal(value);
                case "status" -> expected.orderStatusText = value;
                case "lucky_six", "luckySix" -> expected.luckySix = parseBool(value);
                case "bankerPair" -> expected.bankerPair = parseBool(value);
                case "playerPair" -> expected.playerPair = parseBool(value);
                case "bankerCards" -> expected.bankerCards = Integer.parseInt(value.replaceAll("[^\\d]", ""));
                case "hit" -> expected.hit = parseBool(value);
                default -> {
                }
            }
        }
        if (raw.contains("无baccarat_order") || raw.contains("无订单")) {
            expected.expectNoOrder = true;
        }
        if (raw.contains("无Outbox FREEZE") || raw.contains("无Outbox")) {
            expected.expectNoOutboxFreeze = true;
        }
        if (raw.contains("余额不变")) {
            expected.expectBalanceUnchanged = true;
        }
        if (raw.contains("DUPLICATE_OPERATION") || raw.contains("本局已下注")) {
            expected.expectDuplicateOperation = true;
        }
        if (raw.contains("ACCOUNT_FROZEN") || raw.contains("风控")) {
            expected.expectRiskBlocked = true;
        }
        if (raw.contains("AREA_LIMIT_EXCEEDED")) {
            expected.expectAreaLimitExceeded = true;
        }
        if (raw.contains("ORDER_STATUS_ERROR") || raw.contains("下注已截止")) {
            expected.expectOrderStatusError = true;
        }
        if (raw.contains("TABLE_CLOSED")) {
            expected.expectTableClosed = true;
        }
        if (raw.contains("WALLET_FREEZE") || raw.contains("Outbox FREEZE")) {
            expected.expectOutboxFreeze = true;
        }
        if (raw.contains("CASINO_SETTLE")) {
            expected.expectCasinoSettle = true;
        }
        if (raw.contains("settleType=PUSH") || raw.contains("Ledger settleType=PUSH")) {
            expected.expectLedgerPush = true;
        }
        if (raw.contains("settleType=LOSE")) {
            expected.expectLedgerLose = true;
        }
        if (raw.contains("status=1(FROZEN") || raw.contains("FROZEN/PLAYING")) {
            expected.expectFrozenStatus = true;
        }
        if (raw.contains("SETTLED")) {
            expected.expectSettledStatus = true;
        }
        if (raw.contains("CANCELLED")) {
            expected.expectCancelledStatus = true;
        }
        if (raw.contains("相同orderNo") || raw.contains("无重复订单")) {
            expected.expectIdempotentSameOrder = true;
        }
        return expected;
    }

    private static String mapCnArea(String cn) {
        return switch (cn) {
            case "庄" -> "BANKER";
            case "闲" -> "PLAYER";
            case "和" -> "TIE";
            default -> cn;
        };
    }

    private static BigDecimal decimal(String value) {
        String cleaned = value.replaceAll("[^\\d.\\-]", "");
        if (cleaned.isBlank()) {
            return null;
        }
        return new BigDecimal(cleaned);
    }

    private static Boolean parseBool(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim().toLowerCase();
        if (v.equals("true") || v.equals("1") || v.equals("yes") || v.equals("命中") || v.equals("hit")) {
            return true;
        }
        if (v.equals("false") || v.equals("0") || v.equals("no") || v.equals("未中")) {
            return false;
        }
        return null;
    }

    public static class ParsedExpected {
        public String raw;
        public String roundResult;
        public String settleResult;
        public BigDecimal netAmount;
        public BigDecimal totalPayout;
        public BigDecimal totalStake;
        public BigDecimal winAmount;
        public BigDecimal payout;
        public String orderStatusText;
        public Boolean luckySix;
        public Boolean bankerPair;
        public Boolean playerPair;
        public Integer bankerCards;
        public Boolean hit;
        public boolean expectNoOrder;
        public boolean expectNoOutboxFreeze;
        public boolean expectBalanceUnchanged;
        public boolean expectDuplicateOperation;
        public boolean expectRiskBlocked;
        public boolean expectAreaLimitExceeded;
        public boolean expectOrderStatusError;
        public boolean expectTableClosed;
        public boolean expectOutboxFreeze;
        public boolean expectCasinoSettle;
        public boolean expectLedgerPush;
        public boolean expectLedgerLose;
        public boolean expectFrozenStatus;
        public boolean expectSettledStatus;
        public boolean expectCancelledStatus;
        public boolean expectIdempotentSameOrder;
        public final Map<String, BigDecimal> areaPayouts = new LinkedHashMap<>();
        public final Map<String, String> assignments = new LinkedHashMap<>();
        public final List<String> mustContain = new ArrayList<>();
    }
}
