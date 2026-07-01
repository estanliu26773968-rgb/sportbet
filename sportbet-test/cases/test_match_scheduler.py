"""Match Scheduler: auto lifecycle NOT_STARTED → LIVE → FINISHED → SETTLED."""

from __future__ import annotations

import allure
import pytest

from common.async_wait_util import wait_for


@allure.feature("Match Scheduler")
@pytest.mark.simulator
class TestMatchScheduler:
    def test_scheduler_stop_and_status(self, match_simulator):
        stop = match_simulator.scheduler_stop()
        assert stop["code"] == 0
        status = match_simulator.scheduler_status()
        assert status["code"] == 0
        assert status["data"]["autoSchedulerRunning"] is False

    def test_manual_trigger_full_lifecycle(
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

        match_simulator.scheduler_stop()
        match_simulator.reset(match_id)

        payment_api.recharge(td["recharge_amount"])
        payment_api.callback_success(ctx.order_no, td["recharge_amount"])

        pre = sports_api.get_odds(match_id)
        assert pre["code"] == 0
        bet = sports_api.bet(td["bet_stake"])
        assert bet["code"] == 0
        bet_order_no = ctx.bet_order_no

        match_simulator.scheduler_arm(match_id)
        kick = match_simulator.scheduler_trigger_match(match_id)
        assert kick["code"] == 0
        assert kick["data"]["match"]["matchStatus"] == 1

        live = match_simulator.find_live_odds(kick, "HOME")
        live_bet = sports_api.live_bet(
            td["bet_stake"],
            odds_id=int(live["oddsId"]),
            odds_value=float(live["odds"]),
            odds_version=int(live["version"]),
        )
        assert live_bet["code"] == 0

        for _ in range(3):
            match_simulator.scheduler_trigger_match(match_id)

        match_simulator.finish(match_id, home_score=2, away_score=1)

        wait_for(
            lambda: (
                db_client.fetch_one(
                    "SELECT status FROM bet_order WHERE order_no = %s",
                    (bet_order_no,),
                ) or {}
            ).get("status") == 2,
            timeout=config["async_wait"]["settlement_timeout"],
            interval=config["async_wait"]["default_interval"],
            description="scheduler path bet settled",
        )

        match_simulator.scheduler_trigger_match(match_id)
        sched = match_simulator.scheduler_status()
        tracks = sched["data"]["tracks"]
        track = next((t for t in tracks if t["matchId"] == match_id), None)
        if track:
            assert track["schedulerPhase"] in ("FINISHED", "SETTLED")

        assert_engine.assert_bet_order_settled(bet_order_no)
