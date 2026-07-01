package baccarat;

import client.BaccaratApiClient;
import config.TestConfig;
import data.ExpectedResultParser;
import data.InputDataParser;
import data.TestCaseDocument.TestCase;
import io.qameta.allure.Allure;
import utils.DbClient;
import utils.DbClient.MapRow;
import utils.IdempotentKeys;
import utils.JsonValues;
import utils.RoundWaiter;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class BaccaratScenarioRunner {

    public ScenarioResult runBetScenario(TestCase testCase) {
        InputDataParser.ParsedInput input = InputDataParser.parse(testCase.getInputData());
        ExpectedResultParser.ParsedExpected expected = ExpectedResultParser.parse(testCase.getExpectedResult());
        long tableId = input.tableId != null ? input.tableId : TestConfig.DEFAULT_TABLE_ID;
        String idempotentKey = IdempotentKeys.forCase(testCase.getCaseId(), input.idempotentKeyTemplate);

        try (DbClient db = DbClient.open()) {
            DbClient.TestUser user = db.prepareUser(TestConfig.DEFAULT_WALLET_BALANCE);
            BaccaratApiClient api = new BaccaratApiClient(user.token());
            BigDecimal balanceBefore = db.availableBalance(user.userId());

            List<Map<String, Object>> betAreas = input.betAreas.stream()
                    .map(a -> BaccaratApiClient.betArea(a.area(), a.amount()))
                    .collect(Collectors.toList());
            if (betAreas.isEmpty()) {
                betAreas = List.of(BaccaratApiClient.betArea("BANKER", new BigDecimal("100")));
            }

            int attempt = 0;
            while (attempt < TestConfig.OUTCOME_RETRY_MAX) {
                attempt++;
                Map<String, Object> round = api.getRound(tableId);
                Long roundId = JsonValues.asLong(round.get("roundId"));
                Map<String, Object> betResp = api.placeBet(tableId, betAreas, idempotentKey + "-a" + attempt,
                        input.debugSeedOptional().orElse(null));
                Object code = betResp.get("code");
                if (code != null && JsonValues.apiCode(code) != 0) {
                    String message = String.valueOf(betResp.get("message"));
                    if (isRetryableBetError(betResp)) {
                        Allure.step("Bet retry attempt=" + attempt + " code=" + code + " msg=" + message);
                        sleepBriefly();
                        continue;
                    }
                    return ScenarioResult.failure(testCase, betResp, expected, input);
                }
                @SuppressWarnings("unchecked")
                Map<String, Object> betData = (Map<String, Object>) betResp.get("data");
                String orderNo = String.valueOf(betData.get("orderNo"));
                MapRow orderRow = RoundWaiter.waitOrderSettled(db, orderNo);
                MapRow roundRow = db.findRound(orderRow.longValue("round_id"));

                if (!matchesOutcome(roundRow, input)) {
                    String resultText = roundRow == null ? "null" : roundRow.str("result");
                    Allure.step("Outcome mismatch attempt=" + attempt + " result=" + resultText);
                    user = db.prepareUser(TestConfig.DEFAULT_WALLET_BALANCE);
                    api = new BaccaratApiClient(user.token());
                    continue;
                }

                Map<String, Object> orderApi = api.getOrder(orderNo);
                MapRow freezeRow = db.findFreezeRecord(orderNo);
                MapRow settleLedger = db.findSettleLedger(orderNo);
                int outboxFreeze = db.countOutboxFreeze(orderNo);
                BigDecimal balanceAfter = db.availableBalance(user.userId());

                return new ScenarioResult(testCase, input, expected, orderNo, orderApi, orderRow, roundRow,
                        freezeRow, settleLedger, outboxFreeze, balanceBefore, balanceAfter, betResp, true);
            }
            throw new AssertionError("Unable to reach required round outcome for " + testCase.getCaseId()
                    + " after " + TestConfig.OUTCOME_RETRY_MAX + " attempts");
        }
    }

    private static boolean matchesOutcome(MapRow roundRow, InputDataParser.ParsedInput input) {
        if (roundRow == null) {
            return false;
        }
        if (input.requiredRoundResult != null
                && !input.requiredRoundResult.equalsIgnoreCase(roundRow.str("result"))) {
            return false;
        }
        if (input.requiresLuckySix && roundRow.integer("lucky_six") != 1) {
            return false;
        }
        if (input.requiresBankerPair && roundRow.integer("banker_pair") != 1) {
            return false;
        }
        if (input.requiresPlayerPair && roundRow.integer("player_pair") != 1) {
            return false;
        }
        if (input.requiresNoPair && (roundRow.integer("banker_pair") == 1 || roundRow.integer("player_pair") == 1)) {
            return false;
        }
        return true;
    }

    private static boolean isRetryableBetError(Map<String, Object> betResp) {
        String message = String.valueOf(betResp.get("message"));
        int code = JsonValues.apiCode(betResp.get("code"));
        return message.contains("下注已截止")
                || message.contains("betting closed")
                || code == 3003;
    }

    private static void sleepBriefly() {
        try {
            Thread.sleep(TestConfig.POLL_INTERVAL_MS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }

    public record ScenarioResult(
            TestCase testCase,
            InputDataParser.ParsedInput input,
            ExpectedResultParser.ParsedExpected expected,
            String orderNo,
            Map<String, Object> orderApi,
            MapRow orderRow,
            MapRow roundRow,
            MapRow freezeRow,
            MapRow settleLedger,
            int outboxFreezeCount,
            BigDecimal balanceBefore,
            BigDecimal balanceAfter,
            Map<String, Object> rawBetResponse,
            boolean success
    ) {
        public static ScenarioResult failure(TestCase testCase,
                                             Map<String, Object> betResp,
                                             ExpectedResultParser.ParsedExpected expected,
                                             InputDataParser.ParsedInput input) {
            return new ScenarioResult(testCase, input, expected, null, Map.of(), null, null,
                    null, null, 0, null, null, betResp, false);
        }
    }
}
