package finance;

import assertions.ExpectedAssertions;
import baccarat.BaccaratScenarioRunner;
import cases.CaseExecutor;
import data.TestCaseDocument.TestCase;
import org.assertj.core.api.Assertions;

public class FinanceCaseExecutor implements CaseExecutor {

    private final BaccaratScenarioRunner runner = new BaccaratScenarioRunner();

    @Override
    public boolean supports(TestCase testCase) {
        String id = testCase.getCaseId();
        return id != null && id.startsWith("FF-");
    }

    @Override
    public void execute(TestCase testCase) {
        BaccaratScenarioRunner.ScenarioResult result = runner.runBetScenario(testCase);
        Assertions.assertThat(result.success()).isTrue();

        ExpectedAssertions.assertOrder(result.orderApi(), result.expected());
        ExpectedAssertions.assertDbOrderAndFinance(
                result.orderRow(), result.roundRow(), result.expected(),
                result.freezeRow(), result.settleLedger(), result.outboxFreezeCount());

        if (result.expected().expectOutboxFreeze) {
            Assertions.assertThat(result.outboxFreezeCount()).isGreaterThan(0);
        }
        if (result.expected().expectCasinoSettle) {
            Assertions.assertThat(result.settleLedger()).isNotNull();
        }
        if (result.orderRow() != null && result.freezeRow() != null) {
            ExpectedAssertions.assertDecimalEquals(
                    "freeze=totalStake",
                    result.freezeRow().decimal("amount"),
                    result.orderRow().decimal("total_stake"));
        }
        if (result.expected().netAmount != null) {
            ExpectedAssertions.assertDecimalEquals(
                    "walletDelta",
                    result.balanceAfter().subtract(result.balanceBefore()),
                    result.expected().netAmount);
        }
    }
}
