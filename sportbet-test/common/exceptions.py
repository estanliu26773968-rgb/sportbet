"""SportBet test framework exceptions."""


class SportBetTestError(Exception):
    """Base exception for test framework."""


class FlowStepError(SportBetTestError):
    """Raised when a flow step fails; stops subsequent execution."""

    def __init__(self, step: str, message: str, *, response=None):
        self.step = step
        self.response = response
        super().__init__(f"[{step}] {message}")


class ApiClientError(SportBetTestError):
    """HTTP client level failure after retries."""

    def __init__(self, message: str, *, status_code: int | None = None, body=None):
        self.status_code = status_code
        self.body = body
        super().__init__(message)


class AssertEngineError(SportBetTestError):
    """Assertion failure in assert engine."""


class AsyncWaitTimeout(SportBetTestError):
    """Async condition not met within timeout."""
