package cases;

import data.TestCaseDocument;
import data.TestCaseLoader;
import io.qameta.allure.Allure;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.provider.MethodSource;

import org.junit.jupiter.params.ParameterizedTest;
import support.AllureListener;

import java.util.List;
import java.util.stream.Stream;

@ExtendWith(AllureListener.class)
@Feature("SportBet Baccarat Automation")
public class JsonDrivenTestSuite {

    static Stream<TestCaseDocument.TestCase> jsonCases() {
        List<TestCaseDocument.TestCase> cases = TestCaseLoader.loadFilteredCases();
        if (cases.isEmpty()) {
            throw new IllegalStateException("No test cases matched filters");
        }
        return cases.stream();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("jsonCases")
    @Story("JSON-driven case execution")
    void runJsonCase(TestCaseDocument.TestCase testCase) {
        Allure.label("caseId", testCase.getCaseId());
        Allure.label("groupId", testCase.getGroupId());
        Allure.feature(testCase.getGroupName());
        Allure.story(testCase.getScenario());
        severity(testCase.getPriority());
        Allure.step("Precondition: " + testCase.getPrecondition(), () -> {
        });
        Allure.step("Steps: " + testCase.getSteps(), () -> CaseExecutorRegistry.resolve(testCase).execute(testCase));
    }

    private static void severity(String priority) {
        if ("P0".equalsIgnoreCase(priority)) {
            Allure.label("severity", SeverityLevel.BLOCKER.value());
        } else if ("P1".equalsIgnoreCase(priority)) {
            Allure.label("severity", SeverityLevel.NORMAL.value());
        } else {
            Allure.label("severity", SeverityLevel.MINOR.value());
        }
    }
}
