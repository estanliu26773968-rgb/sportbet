"""Auth domain API wrappers."""

from __future__ import annotations

from typing import Any

from core.api_client import ApiClient
from core.context import ContextMemory


class AuthApi:
    def __init__(self, client: ApiClient, ctx: ContextMemory) -> None:
        self.client = client
        self.ctx = ctx

    def register(self, username: str, password: str, phone: str) -> dict[str, Any]:
        body = {"username": username, "password": password, "phone": phone}
        resp = self.client.post("/api/auth/register", body=body, auth=False)
        data = self.client.get_json(resp)
        if resp.status_code == 200 and data.get("code") == 0:
            uid = data["data"]["userId"]
            self.ctx.update({"user_id": uid, "username": username, "password": password})
        return data

    def login(self, account: str | None = None, password: str | None = None) -> dict[str, Any]:
        body = {
            "account": account or self.ctx.get("username"),
            "password": password or self.ctx.get("password"),
        }
        resp = self.client.post("/api/auth/login", body=body, auth=False)
        data = self.client.get_json(resp)
        if resp.status_code == 200 and data.get("code") == 0:
            self.ctx.update({
                "token": data["data"]["accessToken"],
                "user_id": data["data"]["userInfo"]["userId"],
            })
        return data

    def logout(self) -> dict[str, Any]:
        resp = self.client.post("/api/auth/logout", body={})
        return self.client.get_json(resp)
