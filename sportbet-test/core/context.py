"""Thread-local context memory for full-chain state."""

from __future__ import annotations

import threading
from typing import Any


class ContextMemory:
    """Save and retrieve state across API steps in a test flow."""

    def __init__(self) -> None:
        self._store: dict[str, Any] = {}
        self._lock = threading.RLock()

    def set(self, key: str, value: Any) -> None:
        with self._lock:
            self._store[key] = value

    def get(self, key: str, default: Any = None) -> Any:
        with self._lock:
            return self._store.get(key, default)

    def update(self, mapping: dict[str, Any]) -> None:
        with self._lock:
            self._store.update(mapping)

    def clear(self) -> None:
        with self._lock:
            self._store.clear()

    def as_dict(self) -> dict[str, Any]:
        with self._lock:
            return dict(self._store)

    # Convenience accessors
    @property
    def user_id(self) -> int | None:
        v = self.get("user_id")
        return int(v) if v is not None else None

    @user_id.setter
    def user_id(self, value: int) -> None:
        self.set("user_id", value)

    @property
    def token(self) -> str:
        return str(self.get("token", ""))

    @token.setter
    def token(self, value: str) -> None:
        self.set("token", value)

    @property
    def order_no(self) -> str:
        return str(self.get("order_no", ""))

    @property
    def bet_order_no(self) -> str:
        return str(self.get("bet_order_no", ""))

    @property
    def session_id(self) -> int | None:
        v = self.get("session_id")
        return int(v) if v is not None else None


_context = threading.local()


def get_context() -> ContextMemory:
    if not hasattr(_context, "memory"):
        _context.memory = ContextMemory()
    return _context.memory


def clear_context() -> None:
    get_context().clear()
