"""Trace ID utilities for cross-service log correlation."""

from __future__ import annotations

import threading
import uuid

_local = threading.local()


def new_trace_id() -> str:
    trace_id = uuid.uuid4().hex
    _local.trace_id = trace_id
    return trace_id


def get_trace_id() -> str:
    return getattr(_local, "trace_id", "") or new_trace_id()


def set_trace_id(trace_id: str) -> None:
    _local.trace_id = trace_id


def clear_trace_id() -> None:
    if hasattr(_local, "trace_id"):
        del _local.trace_id
