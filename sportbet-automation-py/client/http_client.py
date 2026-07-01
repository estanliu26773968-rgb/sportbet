"""HTTP client base layer."""

from __future__ import annotations

from typing import Any

import requests

from config import settings


class HttpClient:
    def __init__(self, token: str | None = None) -> None:
        self.session = requests.Session()
        self.session.headers.update(
            {
                "Content-Type": "application/json",
                "Accept": "application/json",
            }
        )
        if token:
            self.set_token(token)

    def set_token(self, token: str) -> None:
        self.session.headers["Authorization"] = f"Bearer {token}"

    def request(self, method: str, path: str, **kwargs: Any) -> dict[str, Any]:
        url = f"{settings.API_BASE_URL.rstrip('/')}{path}"
        kwargs.setdefault("timeout", settings.API_TIMEOUT_SEC)
        response = self.session.request(method, url, **kwargs)
        response.raise_for_status()
        body: dict[str, Any] = response.json()
        return body

    def unwrap_data(self, body: dict[str, Any]) -> dict[str, Any]:
        code = body.get("code", 0)
        if int(code) != 0:
            raise ApiBusinessError(int(code), str(body.get("message", "")))
        data = body.get("data")
        return data if isinstance(data, dict) else {}

    def unwrap_body(self, body: dict[str, Any]) -> dict[str, Any]:
        return body


class ApiBusinessError(Exception):
    def __init__(self, code: int, message: str) -> None:
        super().__init__(f"API business error code={code}, message={message}")
        self.code = code
        self.message = message
