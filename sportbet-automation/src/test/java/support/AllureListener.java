package support;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureLifecycle;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

public class AllureListener implements TestWatcher {

    @Override
    public void testSuccessful(ExtensionContext context) {
        lifecycle(context).updateTestCase(testCase -> testCase.setStatus(io.qameta.allure.model.Status.PASSED));
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        lifecycle(context).updateTestCase(testCase -> {
            testCase.setStatus(io.qameta.allure.model.Status.FAILED);
            testCase.setStatusDetails(new io.qameta.allure.model.StatusDetails().setMessage(cause.getMessage()));
        });
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        lifecycle(context).updateTestCase(testCase -> testCase.setStatus(io.qameta.allure.model.Status.SKIPPED));
    }

    private AllureLifecycle lifecycle(ExtensionContext context) {
        return Allure.getLifecycle();
    }
}
