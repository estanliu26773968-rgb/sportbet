"""Sportsbook domain API wrappers."""

from __future__ import annotations

import uuid
from typing import Any

from core.api_client import ApiClient
from core.context import ContextMemory
from utils.sign_util import sportsbook_result_sign


class SportsApi:
    def __init__(self, client: ApiClient, ctx: ContextMemory, secrets: dict[str, str]) -> None:
        self.client = client
        self.ctx = ctx
        self.secrets = secrets

    def get_odds(self, match_id: int) -> dict[str, Any]:
        resp = self.client.get(f"/api/sportsbook/odds/{match_id}")
        data = self.client.get_json(resp)
        if resp.status_code == 200 and data.get("code") == 0 and data.get("data"):
            first = data["data"][0]
            self.ctx.update({
                "match_id": match_id,
                "odds_id": first["oddsId"],
                "odds_value": first["odds"],
                "odds_version": first["version"],
            })
        return data

    def bet(
        self,
        stake: float,
        *,
        bet_type: str = "PRE_MATCH",
        match_id: int | None = None,
        odds_id: int | None = None,
        odds_value: float | None = None,
        odds_version: int | None = None,
    ) -> dict[str, Any]:
        body = {
            "betType": bet_type,
            "totalStake": stake,
            "selections": [{
                "oddsId": odds_id or self.ctx.get("odds_id"),
                "oddsValue": float(odds_value or self.ctx.get("odds_value")),
                "oddsVersion": int(odds_version or self.ctx.get("odds_version")),
            }],
            "idempotentKey": f"SB_{uuid.uuid4().hex[:16]}",
        }
        resp = self.client.post("/api/sportsbook/bet", body=body)
        data = self.client.get_json(resp)
        if resp.status_code == 200 and data.get("code") == 0:
            self.ctx.set("bet_order_no", data["data"]["orderNo"])
        return data

    def live_bet(
        self,
        stake: float,
        *,
        odds_id: int | None = None,
        odds_value: float | None = None,
        odds_version: int | None = None,
    ) -> dict[str, Any]:
        return self.bet(
            stake,
            bet_type="LIVE",
            odds_id=odds_id,
            odds_value=odds_value,
            odds_version=odds_version,
        )

    def get_odds_by_type(self, match_id: int, bet_type: str) -> list[dict[str, Any]]:
        resp = self.client.get(f"/api/sportsbook/odds/{match_id}")
        data = self.client.get_json(resp)
        assert data.get("code") == 0, data
        return [o for o in (data.get("data") or []) if o.get("betType") == bet_type]

    def result_callback(
        self,
        match_id: int,
        home_score: int = 2,
        away_score: int = 1,
    ) -> dict[str, Any]:
        body, _ = sportsbook_result_sign(
            self.secrets["sportsbook_api_key"],
            match_id=match_id,
            home_score=home_score,
            away_score=away_score,
        )
        resp = self.client.post("/third/sportsbook/result", body=body, auth=False)
        return self.client.get_json(resp)
