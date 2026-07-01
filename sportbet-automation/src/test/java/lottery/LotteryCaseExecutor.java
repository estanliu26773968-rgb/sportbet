package lottery;

import assertions.ExpectedAssertions;
import cases.CaseExecutor;
import client.ApiSupport;
import config.TestConfig;
import data.TestCaseDocument.TestCase;
import org.assertj.core.api.Assertions;
import utils.DbClient;
import utils.JsonValues;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class LotteryCaseExecutor implements CaseExecutor {

    private static final String API_KEY = "sportbet-lottery-result-secret";
    private static final String BET_NUMBERS = "01,05,12,18,25,33|08";
    private static final String DRAW_NUMBERS = "01,05,12,18,25,33|08";

    @Override
    public boolean supports(TestCase testCase) {
        String id = testCase.getCaseId();
        return id != null && id.startsWith("LOT-");
    }

    @Override
    public void execute(TestCase testCase) {
        try (DbClient db = DbClient.open()) {
            switch (testCase.getCaseId()) {
                case "LOT-001" -> executeBetSuccess(db);
                case "LOT-002" -> executeCompoundBet(db);
                case "LOT-003" -> executeClosedIssueReject(db);
                case "LOT-004" -> executeInsufficientBalance(db);
                case "LOT-005" -> executeIdempotentBet(db);
                case "LOT-006" -> executeDrawAndSettle(db);
                default -> throw new IllegalStateException("Unsupported lottery case: " + testCase.getCaseId());
            }
        }
    }

    private void executeBetSuccess(DbClient db) {
        DbClient.TestUser user = db.prepareUser(new BigDecimal("100"));
        String issueNo = db.currentLotteryIssue("SSQ");
        BigDecimal before = db.availableBalance(user.userId());

        Map<String, Object> data = postAuthed(user.token(), "/api/lottery/bet", Map.of(
                "lotteryType", "SSQ",
                "issueNo", issueNo,
                "betNumbers", BET_NUMBERS,
                "betCount", 1,
                "multiple", 1,
                "idempotentKey", "lot-001-" + System.nanoTime()));

        Assertions.assertThat(data.get("orderNo")).isNotNull();
        String orderNo = data.get("orderNo").toString();
        waitUntilFrozen(db, orderNo);

        ExpectedAssertions.assertDecimalEquals("balance after bet freeze",
                db.availableBalance(user.userId()), before.subtract(new BigDecimal("2.0000")));
        Assertions.assertThat(db.lotteryOrderStatus(orderNo)).isEqualTo(5);
        Assertions.assertThat(db.countOutboxFreeze(orderNo)).isGreaterThan(0);
        Assertions.assertThat(db.countLedgerByOrder(orderNo, "LOTTERY_BET")).isGreaterThan(0);
    }

    private void executeCompoundBet(DbClient db) {
        DbClient.TestUser user = db.prepareUser(new BigDecimal("200"));
        String issueNo = db.currentLotteryIssue("SSQ");
        String compoundNumbers = "01,02,03,04,05,06,07|08";

        Map<String, Object> data = postAuthed(user.token(), "/api/lottery/bet", Map.of(
                "lotteryType", "SSQ",
                "issueNo", issueNo,
                "betNumbers", compoundNumbers,
                "betMode", 2,
                "betCount", 7,
                "multiple", 1,
                "idempotentKey", "lot-002-" + System.nanoTime()));

        String orderNo = data.get("orderNo").toString();
        waitUntilFrozen(db, orderNo);
        Assertions.assertThat(db.countLotteryBetLines(orderNo)).isEqualTo(7);
        ExpectedAssertions.assertDecimalEquals("compound amount",
                new BigDecimal(data.get("amount").toString()), new BigDecimal("14.0000"));
    }

    private void executeClosedIssueReject(DbClient db) {
        DbClient.TestUser user = db.prepareUser(new BigDecimal("100"));
        String issueNo = db.currentLotteryIssue("SSQ");
        db.closeLotteryIssue("SSQ", issueNo);

        var response = ApiSupport.authed(user.token())
                .body(Map.of(
                        "lotteryType", "SSQ",
                        "issueNo", issueNo,
                        "betNumbers", BET_NUMBERS,
                        "betCount", 1,
                        "multiple", 1))
                .post("/api/lottery/bet");
        Map<String, Object> body = response.jsonPath().getMap(".");
        Assertions.assertThat(JsonValues.apiCode(body.get("code"))).isNotZero();
    }

    private void executeInsufficientBalance(DbClient db) {
        DbClient.TestUser user = db.prepareUser(new BigDecimal("1"));
        String issueNo = db.currentLotteryIssue("SSQ");
        BigDecimal before = db.availableBalance(user.userId());

        var response = ApiSupport.authed(user.token())
                .body(Map.of(
                        "lotteryType", "SSQ",
                        "issueNo", issueNo,
                        "betNumbers", BET_NUMBERS,
                        "betCount", 1,
                        "multiple", 1,
                        "idempotentKey", "lot-004-" + System.nanoTime()))
                .post("/api/lottery/bet");
        String orderNo = response.jsonPath().getString("data.orderNo");
        if (orderNo != null) {
            sleepMs(5000);
        }
        ExpectedAssertions.assertDecimalEquals("balance unchanged on insufficient funds",
                db.availableBalance(user.userId()), before);
    }

    private void executeIdempotentBet(DbClient db) {
        DbClient.TestUser user = db.prepareUser(new BigDecimal("100"));
        String issueNo = db.currentLotteryIssue("SSQ");
        String key = "lot-005-" + System.nanoTime();
        Map<String, Object> body = Map.of(
                "lotteryType", "SSQ",
                "issueNo", issueNo,
                "betNumbers", BET_NUMBERS,
                "betCount", 1,
                "multiple", 1,
                "idempotentKey", key);

        Map<String, Object> first = postAuthed(user.token(), "/api/lottery/bet", body);
        Map<String, Object> second = postAuthed(user.token(), "/api/lottery/bet", body);
        Assertions.assertThat(first.get("orderNo")).isEqualTo(second.get("orderNo"));
        Assertions.assertThat(db.countLotteryOrdersByKey(user.userId(), key)).isEqualTo(1);
    }

    private void executeDrawAndSettle(DbClient db) {
        DbClient.TestUser user = db.prepareUser(new BigDecimal("100"));
        String issueNo = db.ensureOpenLotteryIssue("SSQ");
        Map<String, Object> bet = postAuthed(user.token(), "/api/lottery/bet", Map.of(
                "lotteryType", "SSQ",
                "issueNo", issueNo,
                "betNumbers", DRAW_NUMBERS,
                "betCount", 1,
                "multiple", 1,
                "idempotentKey", "lot-006-" + System.nanoTime()));
        String orderNo = bet.get("orderNo").toString();
        waitUntilFrozen(db, orderNo);
        BigDecimal before = db.availableBalance(user.userId());

        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String sign = signDraw(issueNo, DRAW_NUMBERS, timestamp);
        var drawResp = ApiSupport.baseRequest()
                .body(Map.of(
                        "issueNo", issueNo,
                        "result", DRAW_NUMBERS,
                        "timestamp", timestamp,
                        "sign", sign))
                .post("/third/lottery/result");
        Assertions.assertThat(drawResp.getStatusCode()).isEqualTo(200);

        waitUntilSettled(db, orderNo, 30000);
        Assertions.assertThat(db.lotteryOrderStatus(orderNo)).isIn(2, 3);
        Assertions.assertThat(db.availableBalance(user.userId())).isGreaterThan(before);
        Assertions.assertThat(db.countLotterySettlement(orderNo)).isEqualTo(1);
    }

    private void waitUntilFrozen(DbClient db, String orderNo) {
        long deadline = System.currentTimeMillis() + 15000;
        while (System.currentTimeMillis() < deadline) {
            int status = db.lotteryOrderStatus(orderNo);
            if (status == 5 || status == 4) {
                return;
            }
            sleepMs(500);
        }
        throw new IllegalStateException("order not frozen: " + orderNo);
    }

    private void waitUntilSettled(DbClient db, String orderNo, long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            int status = db.lotteryOrderStatus(orderNo);
            if (status == 1 || status == 2 || status == 3) {
                return;
            }
            sleepMs(1000);
        }
        throw new IllegalStateException("order not settled: " + orderNo);
    }

    private static void sleepMs(long ms) {
        try {
            TimeUnit.MILLISECONDS.sleep(ms);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }

    private static String signDraw(String issueNo, String result, String timestamp) {
        String content = "issueNo=" + issueNo + "&result=" + result + "&timestamp=" + timestamp;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(API_KEY.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> postAuthed(String token, String path, Map<String, Object> body) {
        var response = ApiSupport.authed(token).body(body).post(path);
        Map<String, Object> envelope = response.jsonPath().getMap(".");
        Assertions.assertThat(JsonValues.apiCode(envelope.get("code"))).isZero();
        return (Map<String, Object>) envelope.get("data");
    }
}
