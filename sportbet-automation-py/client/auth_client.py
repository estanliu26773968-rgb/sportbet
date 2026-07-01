"""Authentication API client."""

from __future__ import annotations

import allure

from client.http_client import HttpClient


class AuthClient(HttpClient):
    @allure.step("POST /api/auth/register username={username}")
    def register(self, username: str, password: str, phone: str) -> None:
        self.request(
            "POST",
            "/api/auth/register",
            json={"username": username, "password": password, "phone": phone},
        )

    @allure.step("POST /api/auth/login account={account}")
    def login(self, account: str, password: str) -> dict:
        body = self.request(
            "POST",
            "/api/auth/login",
            json={"account": account, "password": password},
        )
        data = self.unwrap_data(body)
        user_info = data.get("userInfo") or {}
        return {
            "accessToken": data.get("accessToken"),
            "userId": user_info.get("userId"),
        }
