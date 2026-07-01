package cases;

import assertions.ExpectedAssertions;
import baccarat.BaccaratScenarioRunner;
import data.TestCaseDocument.TestCase;
import org.assertj.core.api.Assertions;

public class BaccaratCaseExecutor implements CaseExecutor {

    private final BaccaratScenarioRunner runner = new BaccaratScenarioRunner();

    @Override
    public boolean supports(TestCase testCase) {
        String id = testCase.getCaseId();
        return id != null && id.startsWith("BC-");
    }

    @Override
    public void execute(TestCase testCase) {
        BaccaratScenarioRunner.ScenarioResult result = runner.runBetScenario(testCase);
        Assertions.assertThat(result.success())
                .as("bet should succeed for " + testCase.getCaseId())
                .isTrue();
        ExpectedAssertions.assertOrder(result.orderApi(), result.expected());
        ExpectedAssertions.assertDbOrderAndFinance(
                result.orderRow(),
                result.roundRow(),
                result.expected(),
                result.freezeRow(),
                result.settleLedger(),
                result.outboxFreezeCount()
        );
        if (result.expected().netAmount != null) {
            ExpectedAssertions.assertDecimalEquals(
                    "walletDelta",
                    result.balanceAfter().subtract(result.balanceBefore()),
                    result.expected().netAmount
            );
        }
    }
}
