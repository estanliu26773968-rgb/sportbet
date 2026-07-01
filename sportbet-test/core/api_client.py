"""HTTP API client with retry, trace headers and structured logging."""

from __future__ import annotations

import logging
import time
from typing import Any

import requests
from requests import Response
from requests.exceptions import ConnectionError as ReqConnectionError
from requests.exceptions import RequestException, Timeout

from common.exceptions import ApiClientError
from core.context import get_context
from utils.trace_util import get_trace_id

logger = logging.getLogger("sportbet-test.api")


class ApiClient:
    def __init__(
        self,
        base_url: str,
        *,
        timeout: int = 30,
        max_retries: int = 3,
        retry_backoff: float = 0.5,
    ) -> None:
        self.base_url = base_url.rstrip("/")
        self.timeout = timeout
        self.max_retries = max_retries
        self.retry_backoff = retry_backoff
        self.session = requests.Session()

    def _build_headers(self, headers: dict[str, str] | None, auth: bool) -> dict[str, str]:
        merged: dict[str, str] = {
            "Content-Type": "application/json",
            "Accept": "application/json",
            "X-Trace-Id": get_trace_id(),
        }
        ctx = get_context()
        if ctx.user_id:
            merged["X-User-Id"] = str(ctx.user_id)
        if headers:
            merged.update(headers)
        if auth and "Authorization" not in merged and ctx.token:
            merged["Authorization"] = f"Bearer {ctx.token}"
        return merged

    def request(
        self,
        method: str,
        path: str,
        *,
        json_body: dict | None = None,
        params: dict | None = None,
        headers: dict[str, str] | None = None,
        auth: bool = True,
        token: str | None = None,
    ) -> Response:
        url = path if path.startswith("http") else f"{self.base_url}{path}"
        req_headers = self._build_headers(headers, auth)
        if token:
            req_headers["Authorization"] = f"Bearer {token}"

        last_exc: Exception | None = None
        for attempt in range(1, self.max_retries + 1):
            try:
                logger.info(
                    "API %s %s attempt=%s body=%s",
                    method,
                    path,
                    attempt,
                    json_body,
                    extra={"user_id": get_context().user_id or "-"},
                )
                resp = self.session.request(
                    method=method.upper(),
                    url=url,
                    json=json_body,
                    params=params,
                    headers=req_headers,
                    timeout=self.timeout,
                )
                logger.info(
                    "API %s %s -> status=%s body=%s",
                    method,
                    path,
                    resp.status_code,
                    resp.text[:500],
                    extra={"user_id": get_context().user_id or "-"},
                )
                return resp
            except (Timeout, ReqConnectionError) as exc:
                last_exc = exc
                logger.warning(
                    "API %s %s network error attempt=%s/%s: %s",
                    method,
                    path,
                    attempt,
                    self.max_retries,
                    exc,
                    extra={"user_id": get_context().user_id or "-"},
                )
                if attempt < self.max_retries:
                    time.sleep(self.retry_backoff * attempt)
            except RequestException as exc:
                logger.error("API unrecoverable error: %s", exc)
                raise ApiClientError(str(exc)) from exc

        raise ApiClientError(
            f"Request failed after {self.max_retries} retries: {method} {path}",
        ) from last_exc

    def get_json(self, resp: Response) -> Any:
        try:
            return resp.json()
        except ValueError as exc:
            raise ApiClientError(
                f"Invalid JSON response status={resp.status_code}",
                status_code=resp.status_code,
                body=resp.text,
            ) from exc

    def post(self, path: str, body: dict | None = None, **kwargs) -> Response:
        return self.request("POST", path, json_body=body, **kwargs)

    def get(self, path: str, **kwargs) -> Response:
        return self.request("GET", path, **kwargs)

    def put(self, path: str, body: dict | None = None, **kwargs) -> Response:
        return self.request("PUT", path, json_body=body, **kwargs)
