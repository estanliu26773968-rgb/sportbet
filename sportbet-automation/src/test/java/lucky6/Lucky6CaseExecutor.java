package lucky6;

import cases.BaccaratCaseExecutor;
import data.TestCaseDocument.TestCase;

public class Lucky6CaseExecutor extends BaccaratCaseExecutor {

    @Override
    public boolean supports(TestCase testCase) {
        String id = testCase.getCaseId();
        return id != null && id.startsWith("L6-");
    }
}
