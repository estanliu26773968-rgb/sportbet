package cases;

import data.TestCaseDocument.TestCase;

public interface CaseExecutor {
    boolean supports(TestCase testCase);

    void execute(TestCase testCase);
}
