"""Idempotent key generation."""

from __future__ import annotations

import time


def for_case(case_id: str, template: str | None = None) -> str:
    if template and template.strip() and "{ts}" not in template:
        return template.strip()
    base = template.replace("{ts}", str(int(time.time() * 1000))) if template else case_id
    return f"{base}-{time.time_ns()}"


def stable_for_case(case_id: str) -> str:
    return f"{case_id}-IDEM-STABLE"
