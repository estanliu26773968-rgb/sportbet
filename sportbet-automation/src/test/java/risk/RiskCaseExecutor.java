package risk;

import assertions.ExpectedAssertions;
import cases.CaseExecutor;
import client.BaccaratApiClient;
import config.TestConfig;
import data.ExpectedResultParser;
import data.InputDataParser;
import data.TestCaseDocument.TestCase;
import org.assertj.core.api.Assertions;
import utils.DbClient;
import utils.IdempotentKeys;
import utils.JsonValues;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class RiskCaseExecutor implements CaseExecutor {

    @Override
    public boolean supports(TestCase testCase) {
        String id = testCase.getCaseId();
        return id != null && id.startsWith("EX-");
    }

    @Override
    public void execute(TestCase testCase) {
        InputDataParser.ParsedInput input = InputDataParser.parse(testCase.getInputData());
        ExpectedResultParser.ParsedExpected expected = ExpectedResultParser.parse(testCase.getExpectedResult());
        long tableId = input.tableId != null ? input.tableId : TestConfig.DEFAULT_TABLE_ID;

        try (DbClient db = DbClient.open()) {
            if ("EX-008".equals(testCase.getCaseId()) || testCase.getExpectedResult().contains("余额不足")) {
                executeInsufficientBalance(db, tableId, testCase, input, expected);
                return;
            }
            if ("EX-003".equals(testCase.getCaseId()) || expected.expectIdempotentSameOrder) {
                executeIdempotent(db, tableId, testCase, input, expected);
                return;
            }
            if ("EX-004".equals(testCase.getCaseId()) || expected.expectDuplicateOperation) {
                executeDuplicateRoundBet(db, tableId, testCase, input, expected);
                return;
            }
            executeGenericNegative(db, tableId, testCase, input, expected);
        }
    }

    private void executeInsufficientBalance(DbClient db,
                                            long tableId,
                                            TestCase testCase,
                                            InputDataParser.ParsedInput input,
                                            ExpectedResultParser.ParsedExpected expected) {
        DbClient.TestUser user = db.prepareUser(new BigDecimal("10"));
        BaccaratApiClient api = new BaccaratApiClient(user.token());
        BigDecimal before = db.availableBalance(user.userId());
        List<Map<String, Object>> betAreas = areas(input, new BigDecimal("100"));
        Map<String, Object> resp = api.placeBet(tableId, betAreas, IdempotentKeys.forCase(testCase.getCaseId(), null), input.debugSeed);
        Object code = resp.get("code");
        Assertions.assertThat(code).isNotNull();
        Assertions.assertThat(db.findOrderByNo(extractOrderNo(resp))).isNull();
        ExpectedAssertions.assertDecimalEquals("balance unchanged", db.availableBalance(user.userId()), before);
    }

    private void executeIdempotent(DbClient db,
                                   long tableId,
                                   TestCase testCase,
                                   InputDataParser.ParsedInput input,
                                   ExpectedResultParser.ParsedExpected expected) {
        DbClient.TestUser user = db.prepareUser(TestConfig.DEFAULT_WALLET_BALANCE);
        BaccaratApiClient api = new BaccaratApiClient(user.token());
        String key = IdempotentKeys.stableForCase(testCase.getCaseId());
        List<Map<String, Object>> betAreas = areas(input, new BigDecimal("100"));
        Map<String, Object> first = api.placeBet(tableId, betAreas, key, input.debugSeed);
        Map<String, Object> second = api.placeBet(tableId, betAreas, key, input.debugSeed);
        Assertions.assertThat(first.get("code")).isEqualTo(0);
        Assertions.assertThat(second.get("code")).isEqualTo(0);
        @SuppressWarnings("unchecked")
        Map<String, Object> d1 = (Map<String, Object>) first.get("data");
        @SuppressWarnings("unchecked")
        Map<String, Object> d2 = (Map<String, Object>) second.get("data");
        Assertions.assertThat(d2.get("orderNo")).isEqualTo(d1.get("orderNo"));
    }

    private void executeDuplicateRoundBet(DbClient db,
                                          long tableId,
                                          TestCase testCase,
                                          InputDataParser.ParsedInput input,
                                          ExpectedResultParser.ParsedExpected expected) {
        DbClient.TestUser user = db.prepareUser(TestConfig.DEFAULT_WALLET_BALANCE);
        BaccaratApiClient api = new BaccaratApiClient(user.token());
        List<Map<String, Object>> betAreas = areas(input, new BigDecimal("100"));
        Map<String, Object> first = api.placeBet(tableId, betAreas, IdempotentKeys.forCase(testCase.getCaseId(), "A"), input.debugSeed);
        Assertions.assertThat(first.get("code")).isEqualTo(0);
        Map<String, Object> second = api.placeBet(tableId, betAreas, IdempotentKeys.forCase(testCase.getCaseId(), "B"), input.debugSeed);
        Assertions.assertThat(JsonValues.apiCode(second.get("code"))).isNotZero();
    }

    private void executeGenericNegative(DbClient db,
                                        long tableId,
                                        TestCase testCase,
                                        InputDataParser.ParsedInput input,
                                        ExpectedResultParser.ParsedExpected expected) {
        DbClient.TestUser user = db.prepareUser(TestConfig.DEFAULT_WALLET_BALANCE);
        BaccaratApiClient api = new BaccaratApiClient(user.token());
        List<Map<String, Object>> betAreas = areas(input, new BigDecimal("100"));
        Map<String, Object> resp = api.placeBet(tableId, betAreas, IdempotentKeys.forCase(testCase.getCaseId(), null), input.debugSeed);
        if (expected.expectAreaLimitExceeded || expected.expectOrderStatusError || expected.expectTableClosed) {
            Assertions.assertThat(JsonValues.apiCode(resp.get("code"))).isNotZero();
        }
    }

    private static List<Map<String, Object>> areas(InputDataParser.ParsedInput input, BigDecimal fallback) {
        if (input.betAreas.isEmpty()) {
            return List.of(BaccaratApiClient.betArea("BANKER", fallback));
        }
        return input.betAreas.stream()
                .map(a -> BaccaratApiClient.betArea(a.area(), a.amount()))
                .collect(Collectors.toList());
    }

    private static String extractOrderNo(Map<String, Object> resp) {
        if (resp.get("data") instanceof Map<?, ?> data && data.get("orderNo") != null) {
            return data.get("orderNo").toString();
        }
        return null;
    }
}
