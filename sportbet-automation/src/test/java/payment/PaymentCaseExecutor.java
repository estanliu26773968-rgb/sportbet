package payment;

import assertions.ExpectedAssertions;
import cases.CaseExecutor;
import client.ApiSupport;
import client.AuthClient;
import config.TestConfig;
import data.TestCaseDocument.TestCase;
import org.assertj.core.api.Assertions;
import utils.DbClient;
import utils.JsonValues;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;

public class PaymentCaseExecutor implements CaseExecutor {

    @Override
    public boolean supports(TestCase testCase) {
        String id = testCase.getCaseId();
        return id != null && id.startsWith("PAY-");
    }

    @Override
    public void execute(TestCase testCase) {
        try (DbClient db = DbClient.open()) {
            switch (testCase.getCaseId()) {
                case "PAY-001" -> executeDepositSuccess(db, testCase);
                case "PAY-002" -> executeWithdrawSuccess(db, testCase);
                case "PAY-003" -> executeWithdrawInsufficient(db, testCase);
                case "PAY-004" -> executeDepositHistory(db, testCase);
                case "PAY-005" -> executeWithdrawHistory(db, testCase);
                case "PAY-006" -> executeLedgerHistory(db, testCase);
                default -> throw new IllegalStateException("Unsupported payment case: " + testCase.getCaseId());
            }
        }
    }

    private void executeDepositSuccess(DbClient db, TestCase testCase) {
        DbClient.TestUser user = db.prepareUser(BigDecimal.ZERO);
        BigDecimal before = db.availableBalance(user.userId());

        Map<String, Object> body = Map.of(
                "amount", 1000,
                "currency", "CNY",
                "channel", "BANK");
        Map<String, Object> data = postAuthed(user.token(), "/api/payment/deposit", body);

        Assertions.assertThat(data.get("status")).isEqualTo("SUCCESS");
        Assertions.assertThat(data.get("orderNo")).isNotNull();
        ExpectedAssertions.assertDecimalEquals("balance after deposit",
                db.availableBalance(user.userId()), before.add(new BigDecimal("1000")));
        Assertions.assertThat(db.countRechargeOrder(data.get("orderNo").toString())).isEqualTo(1);
        Assertions.assertThat(db.countLedgerByOrder(data.get("orderNo").toString(), "RECHARGE")).isGreaterThan(0);
        Assertions.assertThat(db.countOutboxPaymentSuccess(data.get("orderNo").toString())).isGreaterThan(0);
    }

    private void executeWithdrawSuccess(DbClient db, TestCase testCase) {
        DbClient.TestUser user = db.prepareUser(new BigDecimal("1000"));
        BigDecimal before = db.availableBalance(user.userId());

        Map<String, Object> data = postAuthed(user.token(), "/api/payment/withdraw", Map.of("amount", 200));

        Assertions.assertThat(data.get("status")).isEqualTo("SUCCESS");
        ExpectedAssertions.assertDecimalEquals("balance after withdraw",
                db.availableBalance(user.userId()), before.subtract(new BigDecimal("200")));
        Assertions.assertThat(db.countWithdrawOrder(data.get("orderNo").toString())).isEqualTo(1);
    }

    private void executeWithdrawInsufficient(DbClient db, TestCase testCase) {
        DbClient.TestUser user = db.prepareUser(new BigDecimal("100"));
        BigDecimal before = db.availableBalance(user.userId());

        var response = ApiSupport.authed(user.token())
                .body(Map.of("amount", 500))
                .post("/api/payment/withdraw");
        Map<String, Object> body = response.jsonPath().getMap(".");
        Assertions.assertThat(JsonValues.apiCode(body.get("code"))).isNotZero();

        ExpectedAssertions.assertDecimalEquals("balance unchanged",
                db.availableBalance(user.userId()), before);
    }

    private void executeDepositHistory(DbClient db, TestCase testCase) {
        DbClient.TestUser user = db.prepareUser(BigDecimal.ZERO);
        postAuthed(user.token(), "/api/payment/deposit", Map.of("amount", 1000, "currency", "CNY", "channel", "BANK"));

        Map<String, Object> data = getAuthed(user.token(), "/api/payment/deposit/history?pageNum=1&pageSize=10");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> records = (List<Map<String, Object>>) data.get("records");
        Assertions.assertThat(records).isNotEmpty();
        Assertions.assertThat(records.get(0).get("orderNo")).isNotNull();
        Assertions.assertThat(records.get(0).get("channel")).isEqualTo("BANK");
    }

    private void executeWithdrawHistory(DbClient db, TestCase testCase) {
        DbClient.TestUser user = db.prepareUser(new BigDecimal("1000"));
        postAuthed(user.token(), "/api/payment/withdraw", Map.of("amount", 200));

        Map<String, Object> data = getAuthed(user.token(), "/api/payment/withdraw/history?pageNum=1&pageSize=10");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> records = (List<Map<String, Object>>) data.get("records");
        Assertions.assertThat(records).isNotEmpty();
        Assertions.assertThat(records.get(0).get("status")).isEqualTo("SUCCESS");
    }

    private void executeLedgerHistory(DbClient db, TestCase testCase) {
        DbClient.TestUser user = db.prepareUser(BigDecimal.ZERO);
        postAuthed(user.token(), "/api/payment/deposit", Map.of("amount", 1000, "currency", "CNY", "channel", "BANK"));

        Map<String, Object> data = getAuthed(user.token(), "/api/wallet/ledger/history?page=1&size=20");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> records = (List<Map<String, Object>>) data.get("records");
        Assertions.assertThat(records).isNotEmpty();
        Assertions.assertThat(records.stream().anyMatch(r -> "RECHARGE".equals(r.get("bizType")))).isTrue();
    }

    private static Map<String, Object> postAuthed(String token, String path, Object body) {
        return ApiSupport.unwrapData(ApiSupport.authed(token).body(body).post(path));
    }

    private static Map<String, Object> getAuthed(String token, String path) {
        return ApiSupport.unwrapData(ApiSupport.authed(token).get(path));
    }
}
