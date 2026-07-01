"""Match simulator integration: status progression, live bet, odds change, settlement."""

from __future__ import annotations

import allure
import pytest

from common.async_wait_util import wait_for


@allure.feature("Match Simulator")
@pytest.mark.simulator
class TestMatchSimulator:
    def test_status_progression_not_started_to_live(
        self,
        match_simulator,
        config,
    ):
        match_id = config["test_data"]["match_id"]
        match_simulator.reset(match_id)
        state = match_simulator.kickoff(match_id)
        assert state["code"] == 0
        match = state["data"]["match"]
        assert match["matchStatusDesc"] == "进行中"
        assert match["matchStatus"] == 1

    def test_live_bet_after_kickoff(
        self,
        test_user,
        match_simulator,
        sports_api,
        wallet_api,
        payment_api,
        config,
        data_cleaner,
        ctx,
    ):
        td = config["test_data"]
        match_id = td["match_id"]
        data_cleaner.clear_user_data(ctx.user_id)

        payment_api.recharge(td["recharge_amount"])
        payment_api.callback_success(ctx.order_no, td["recharge_amount"])

        match_simulator.reset(match_id)
        kickoff = match_simulator.kickoff(match_id)
        assert kickoff["code"] == 0

        live = match_simulator.find_live_odds(kickoff, "HOME")
        bet = sports_api.live_bet(
            td["bet_stake"],
            odds_id=int(live["oddsId"]),
            odds_value=float(live["odds"]),
            odds_version=int(live["version"]),
        )
        assert bet["code"] == 0, bet
        assert bet["data"]["betType"] == "LIVE"

    def test_odds_change_bumps_version(
        self,
        match_simulator,
        sports_api,
        config,
    ):
        match_id = config["test_data"]["match_id"]
        match_simulator.reset(match_id)
        kickoff = match_simulator.kickoff(match_id)
        live = match_simulator.find_live_odds(kickoff, "HOME")
        odds_id = int(live["oddsId"])
        old_version = int(live["version"])

        updated = match_simulator.update_odds(match_id, odds_id=odds_id, odds=1.88)
        assert updated["code"] == 0
        new_live = match_simulator.find_live_odds(updated, "HOME")
        assert int(new_live["version"]) == old_version + 1
        assert float(new_live["odds"]) == 1.88

        api_odds = sports_api.get_odds_by_type(match_id, "LIVE")
        home = next(o for o in api_odds if o["selection"] == "HOME")
        assert int(home["version"]) == old_version + 1

    def test_finish_triggers_settlement(
        self,
        test_user,
        match_simulator,
        sports_api,
        payment_api,
        assert_engine,
        db_client,
        config,
        data_cleaner,
        ctx,
    ):
        td = config["test_data"]
        match_id = td["match_id"]
        data_cleaner.clear_user_data(ctx.user_id)

        payment_api.recharge(td["recharge_amount"])
        payment_api.callback_success(ctx.order_no, td["recharge_amount"])

        match_simulator.reset(match_id)
        pre = sports_api.get_odds(match_id)
        assert pre["code"] == 0
        bet = sports_api.bet(td["bet_stake"])
        assert bet["code"] == 0, bet
        bet_order_no = ctx.bet_order_no

        finish = match_simulator.finish(match_id, home_score=2, away_score=1)
        assert finish["code"] == 0
        assert finish["data"]["match"]["matchStatusDesc"] == "已结束"

        wait_for(
            lambda: (
                db_client.fetch_one(
                    "SELECT status FROM bet_order WHERE order_no = %s",
                    (bet_order_no,),
                ) or {}
            ).get("status") == 2,
            timeout=config["async_wait"]["settlement_timeout"],
            interval=config["async_wait"]["default_interval"],
            description="bet_order SETTLED after simulator finish",
        )
        assert_engine.assert_bet_order_settled(bet_order_no)

    def test_scenario_script(
        self,
        match_simulator,
        config,
    ):
        match_id = config["test_data"]["match_id"]
        live_odds_id = match_simulator.live_odds_id(match_id, 0)
        result = match_simulator.run_scenario(match_id, [
            {"action": "reset"},
            {"action": "kickoff", "homeScore": 0, "awayScore": 0},
            {"action": "score", "homeScore": 1, "awayScore": 0},
            {"action": "odds", "oddsId": live_odds_id, "odds": 1.75},
            {"action": "finish", "homeScore": 2, "awayScore": 1},
        ])
        assert result["data"]["match"]["matchStatus"] == 2
