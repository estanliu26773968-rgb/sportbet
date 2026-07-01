"""Baccarat API client."""

from __future__ import annotations

from decimal import Decimal
from typing import Any

import allure

from client.http_client import HttpClient


class BaccaratClient(HttpClient):
    @allure.step("GET /api/baccarat/round/{table_id}")
    def get_round(self, table_id: int) -> dict[str, Any]:
        body = self.request("GET", f"/api/baccarat/round/{table_id}")
        return self.unwrap_data(body)

    @allure.step("POST /api/baccarat/bet table_id={table_id} idempotent_key={idempotent_key}")
    def place_bet(
        self,
        table_id: int,
        bet_areas: list[dict[str, Any]],
        idempotent_key: str,
        debug_seed: int | None = None,
    ) -> dict[str, Any]:
        payload: dict[str, Any] = {
            "tableId": table_id,
            "betAreas": bet_areas,
            "idempotentKey": idempotent_key,
        }
        if debug_seed is not None:
            payload["debugSeed"] = debug_seed
        body = self.request("POST", "/api/baccarat/bet", json=payload)
        return self.unwrap_body(body)

    @allure.step("GET /api/baccarat/orders/{order_no}")
    def get_order(self, order_no: str) -> dict[str, Any]:
        body = self.request("GET", f"/api/baccarat/orders/{order_no}")
        return self.unwrap_data(body)

    @allure.step("GET /api/baccarat/orders history page={page_num}")
    def get_history(self, table_id: int | None = None, page_num: int = 1, page_size: int = 20) -> dict[str, Any]:
        params: dict[str, Any] = {"pageNum": page_num, "pageSize": page_size}
        if table_id is not None:
            params["tableId"] = table_id
        body = self.request("GET", "/api/baccarat/orders", params=params)
        return self.unwrap_data(body)

    @staticmethod
    def bet_area(area: str, amount: Decimal | float | int) -> dict[str, Any]:
        return {"area": area, "amount": float(amount)}
