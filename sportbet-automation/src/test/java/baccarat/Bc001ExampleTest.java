package baccarat;

import assertions.ExpectedAssertions;
import data.TestCaseLoader;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import support.AllureListener;

@ExtendWith(AllureListener.class)
@Feature("百家乐基础玩法测试用例")
public class Bc001ExampleTest {

    @Test
    @Story("庄赢-仅庄主注派彩")
    @Severity(SeverityLevel.BLOCKER)
    void BC_001_bankerWinSingleBet() {
        var testCase = TestCaseLoader.loadFilteredCases().stream()
                .filter(c -> "BC-001".equals(c.getCaseId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("BC-001 not found in testcases.json"));

        BaccaratScenarioRunner runner = new BaccaratScenarioRunner();
        BaccaratScenarioRunner.ScenarioResult result = runner.runBetScenario(testCase);

        Assertions.assertThat(result.success())
                .as("bet should succeed for %s, response=%s", testCase.getCaseId(), result.rawBetResponse())
                .isTrue();
        Assertions.assertThat(result.orderNo()).startsWith("BB");

        ExpectedAssertions.assertOrder(result.orderApi(), result.expected());
        ExpectedAssertions.assertDbOrderAndFinance(
                result.orderRow(),
                result.roundRow(),
                result.expected(),
                result.freezeRow(),
                result.settleLedger(),
                result.outboxFreezeCount()
        );

        ExpectedAssertions.assertDecimalEquals("banker payout",
                result.orderRow().decimal("win_amount"), result.expected().areaPayouts.getOrDefault("BANKER", result.expected().payout));
        ExpectedAssertions.assertDecimalEquals("walletDelta",
                result.balanceAfter().subtract(result.balanceBefore()),
                result.expected().netAmount);
    }
}
