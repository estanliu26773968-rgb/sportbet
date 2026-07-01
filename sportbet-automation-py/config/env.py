"""Environment variable helpers."""

from __future__ import annotations

import os


def env(key: str, default: str = "") -> str:
    value = os.getenv(key)
    if value is None or not value.strip():
        value = os.getenv(key.replace(".", "_").upper(), default)
    return value.strip() if value else default


def env_int(key: str, default: int) -> int:
    raw = env(key, str(default))
    return int(raw)


def env_float(key: str, default: float) -> float:
    raw = env(key, str(default))
    return float(raw)


def env_bool(key: str, default: bool = False) -> bool:
    raw = env(key, str(default)).lower()
    return raw in {"1", "true", "yes", "on"}
