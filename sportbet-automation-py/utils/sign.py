"""Request signing helpers (placeholder for future API auth extensions)."""

from __future__ import annotations

import hashlib
import time


def build_timestamp() -> str:
    return str(int(time.time() * 1000))


def md5_sign(*parts: str) -> str:
    payload = "|".join(parts)
    return hashlib.md5(payload.encode("utf-8")).hexdigest()
