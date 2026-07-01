"""Async condition waiter for MQ-driven settlements."""

from __future__ import annotations

import logging
import time
from typing import Callable

from common.exceptions import AsyncWaitTimeout

logger = logging.getLogger("sportbet-test.async")


def wait_for(
    condition_fn: Callable[[], bool],
    *,
    timeout: float = 5,
    interval: float = 0.5,
    description: str = "condition",
) -> None:
    """Poll until condition_fn returns True or timeout."""
    deadline = time.time() + timeout
    attempt = 0
    while time.time() < deadline:
        attempt += 1
        try:
            if condition_fn():
                logger.info("Async wait satisfied: %s attempts=%s", description, attempt)
                return
        except Exception as exc:
            logger.warning("Async wait condition error (%s): %s", description, exc)
        time.sleep(interval)
    raise AsyncWaitTimeout(f"Timeout waiting for {description} after {timeout}s")
