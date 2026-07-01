"""HTTP client for /dev/sportsbook/simulator — drives match lifecycle in automated tests."""

from __future__ import annotations

from typing import Any

from core.api_client import ApiClient


class MatchSimulator:
    """Advance match state in DB: NOT_STARTED → LIVE → FINISHED (+ settlement)."""

    PREFIX = "/third/sportsbook/simulator/match"
    SCHEDULER_PREFIX = "/third/sportsbook/scheduler"

    def __init__(self, client: ApiClient) -> None:
        self.client = client

    def get_state(self, match_id: int) -> dict[str, Any]:
        resp = self.client.get(f"{self.PREFIX}/{match_id}/state", auth=False)
        return self.client.get_json(resp)

    def reset(self, match_id: int) -> dict[str, Any]:
        resp = self.client.post(f"{self.PREFIX}/{match_id}/reset", body={}, auth=False)
        return self.client.get_json(resp)

    def kickoff(self, match_id: int, *, home_score: int = 0, away_score: int = 0) -> dict[str, Any]:
        resp = self.client.post(
            f"{self.PREFIX}/{match_id}/kickoff",
            body={"homeScore": home_score, "awayScore": away_score},
            auth=False,
        )
        return self.client.get_json(resp)

    def update_score(self, match_id: int, *, home_score: int, away_score: int) -> dict[str, Any]:
        resp = self.client.post(
            f"{self.PREFIX}/{match_id}/score",
            body={"homeScore": home_score, "awayScore": away_score},
            auth=False,
        )
        return self.client.get_json(resp)

    def update_odds(
        self,
        match_id: int,
        *,
        odds_id: int,
        odds: float,
        status: int | None = None,
    ) -> dict[str, Any]:
        body: dict[str, Any] = {"oddsId": odds_id, "odds": odds}
        if status is not None:
            body["status"] = status
        resp = self.client.post(f"{self.PREFIX}/{match_id}/odds", body=body, auth=False)
        return self.client.get_json(resp)

    def finish(
        self,
        match_id: int,
        *,
        home_score: int,
        away_score: int,
        status: str = "FINISHED",
    ) -> dict[str, Any]:
        resp = self.client.post(
            f"{self.PREFIX}/{match_id}/finish",
            body={"homeScore": home_score, "awayScore": away_score, "status": status},
            auth=False,
        )
        return self.client.get_json(resp)

    def live_odds_id(self, match_id: int, selection_index: int = 0) -> int:
        """HOME=0, DRAW=1, AWAY=2 → matchId + 1000 + index."""
        return match_id + 1000 + selection_index

    def find_live_odds(self, state: dict[str, Any], selection: str = "HOME") -> dict[str, Any]:
        odds_list = (state.get("data") or {}).get("odds") or []
        for item in odds_list:
            if item.get("betType") == "LIVE" and item.get("selection") == selection:
                return item
        raise AssertionError(f"LIVE odds for {selection} not found in simulator state")

    def run_scenario(self, match_id: int, steps: list[dict[str, Any]]) -> dict[str, Any]:
        """Execute scripted steps: kickoff | score | odds | finish | reset."""
        last: dict[str, Any] = {}
        for step in steps:
            action = step["action"]
            if action == "reset":
                last = self.reset(match_id)
            elif action == "kickoff":
                last = self.kickoff(
                    match_id,
                    home_score=step.get("homeScore", 0),
                    away_score=step.get("awayScore", 0),
                )
            elif action == "score":
                last = self.update_score(
                    match_id,
                    home_score=step["homeScore"],
                    away_score=step["awayScore"],
                )
            elif action == "odds":
                last = self.update_odds(
                    match_id,
                    odds_id=step["oddsId"],
                    odds=step["odds"],
                    status=step.get("status"),
                )
            elif action == "finish":
                last = self.finish(
                    match_id,
                    home_score=step["homeScore"],
                    away_score=step["awayScore"],
                    status=step.get("status", "FINISHED"),
                )
            else:
                raise ValueError(f"Unknown simulator action: {action}")
            assert last.get("code") == 0, last
        return last

    # --- Match Scheduler hooks ---

    def scheduler_status(self) -> dict[str, Any]:
        resp = self.client.get(f"{self.SCHEDULER_PREFIX}/status", auth=False)
        return self.client.get_json(resp)

    def scheduler_start(self) -> dict[str, Any]:
        resp = self.client.post(f"{self.SCHEDULER_PREFIX}/start", body={}, auth=False)
        return self.client.get_json(resp)

    def scheduler_stop(self) -> dict[str, Any]:
        resp = self.client.post(f"{self.SCHEDULER_PREFIX}/stop", body={}, auth=False)
        return self.client.get_json(resp)

    def scheduler_trigger_all(self) -> dict[str, Any]:
        resp = self.client.post(f"{self.SCHEDULER_PREFIX}/trigger", body={}, auth=False)
        return self.client.get_json(resp)

    def scheduler_trigger_match(self, match_id: int) -> dict[str, Any]:
        resp = self.client.post(
            f"{self.SCHEDULER_PREFIX}/match/{match_id}/trigger",
            body={},
            auth=False,
        )
        return self.client.get_json(resp)

    def scheduler_arm(self, match_id: int) -> dict[str, Any]:
        resp = self.client.post(
            f"{self.SCHEDULER_PREFIX}/match/{match_id}/arm",
            body={},
            auth=False,
        )
        return self.client.get_json(resp)
