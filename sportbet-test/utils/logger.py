"""Centralized logging configuration."""

from __future__ import annotations

import logging
import sys

_CONFIGURED = False


def setup_logging(level: int = logging.INFO) -> logging.Logger:
    global _CONFIGURED
    if not _CONFIGURED:
        logging.basicConfig(
            level=level,
            format="%(asctime)s [%(levelname)s] [trace=%(trace_id)s] [user=%(user_id)s] %(name)s - %(message)s",
            datefmt="%Y-%m-%d %H:%M:%S",
            stream=sys.stdout,
        )

        class _ContextFilter(logging.Filter):
            def filter(self, record: logging.LogRecord) -> bool:
                from utils.trace_util import get_trace_id

                record.trace_id = get_trace_id()
                record.user_id = getattr(record, "user_id", "-")
                return True

        root = logging.getLogger()
        root.addFilter(_ContextFilter())
        _CONFIGURED = True
    return logging.getLogger("sportbet-test")
