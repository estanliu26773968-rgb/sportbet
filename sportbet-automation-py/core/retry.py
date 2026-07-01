"""Retry helpers for betting window and settlement polling."""

from __future__ import annotations

import time
from typing import Callable, TypeVar

from tenacity import retry, retry_if_exception_type, stop_after_attempt, wait_fixed

from config import settings

T = TypeVar("T")


def is_retryable_bet_code(code: int, message: str) -> bool:
    return code == 3003 or "下注已截止" in message or "betting closed" in message.lower()


@retry(
    stop=stop_after_attempt(5),
    wait=wait_fixed(settings.POLL_INTERVAL_SEC),
    retry=retry_if_exception_type(AssertionError),
    reraise=True,
)
def wait_until(predicate: Callable[[], bool], message: str, timeout_sec: float | None = None) -> None:
    timeout = timeout_sec or settings.SETTLEMENT_WAIT_MAX_SEC
    deadline = time.time() + timeout
    while time.time() < deadline:
        if predicate():
            return
        time.sleep(settings.POLL_INTERVAL_SEC)
    raise AssertionError(message)


def poll_value(fetch: Callable[[], T | None], message: str, timeout_sec: float | None = None) -> T:
    result: T | None = None
    timeout = timeout_sec or settings.SETTLEMENT_WAIT_MAX_SEC
    deadline = time.time() + timeout
    while time.time() < deadline:
        result = fetch()
        if result is not None:
            return result
        time.sleep(settings.POLL_INTERVAL_SEC)
    raise AssertionError(message)
