package cases;

import data.TestCaseDocument.TestCase;
import finance.FinanceCaseExecutor;
import lottery.LotteryCaseExecutor;
import lucky6.Lucky6CaseExecutor;
import payment.PaymentCaseExecutor;
import risk.RiskCaseExecutor;

import java.util.List;

public final class CaseExecutorRegistry {

    private static final List<CaseExecutor> EXECUTORS = List.of(
            new PaymentCaseExecutor(),
            new LotteryCaseExecutor(),
            new RiskCaseExecutor(),
            new FinanceCaseExecutor(),
            new Lucky6CaseExecutor(),
            new BaccaratCaseExecutor()
    );

    private CaseExecutorRegistry() {
    }

    public static CaseExecutor resolve(TestCase testCase) {
        return EXECUTORS.stream()
                .filter(e -> e.supports(testCase))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No executor for " + testCase.getCaseId()));
    }
}
