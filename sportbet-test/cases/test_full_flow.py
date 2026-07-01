"""Full-chain money flow: register → recharge → bet → settle → ledger verify."""

from __future__ import annotations

import time
import uuid

import allure
import pytest

from common.async_wait_util import wait_for
from db.cleaner import DataCleaner


@allure.feature("Full Flow")
@allure.story("资金全链路")
@pytest.mark.full_flow
class TestFullFlow:
    def test_register_login_recharge_bet_settle_ledger(
        self,
        test_user,
        ctx,
        data_cleaner: DataCleaner,
        auth_api,
        wallet_api,
        payment_api,
        sports_api,
        assert_engine,
        db_client,
        config,
        flow_engine,
        idempotency_validator,
    ):
        """
        注册 → 登录 → 充值 → 支付回调 → 投注 → 等待结算 → 校验 wallet / ledger / 订单
        """
        td = config["test_data"]
        user_id = ctx.user_id
        assert user_id is not None

        with allure.step("清理用户历史数据"):
            data_cleaner.clear_user_data(user_id)

        with allure.step("查询初始余额"):
            bal0 = wallet_api.balance()
            assert bal0["code"] == 0
            balance_before = float((bal0.get("data") or {}).get("availableBalance", 0))

        with allure.step("创建充值订单"):
            recharge = payment_api.recharge(td["recharge_amount"])
            assert recharge["code"] == 0
            order_no = ctx.order_no
            allure.attach(order_no, "recharge_order_no", allure.attachment_type.TEXT)

        with allure.step("模拟支付成功回调"):
            cb = payment_api.callback_success(order_no, td["recharge_amount"])
            assert cb.get("code") in ("SUCCESS", 0, 200), cb

        with allure.step("等待充值入账"):
            wait_for(
                lambda: assert_engine.assert_recharge_success(order_no) is not None,
                timeout=config["async_wait"]["default_timeout"],
                interval=config["async_wait"]["default_interval"],
                description="recharge_order SUCCESS",
            )

        with allure.step("校验充值后余额"):
            recharge_row = db_client.fetch_one(
                "SELECT actual_amount, amount FROM recharge_order WHERE order_no = %s",
                (order_no,),
            )
            credited = float(
                recharge_row.get("actual_amount") or recharge_row.get("amount") or td["recharge_amount"]
            )
            expected_min = balance_before + credited - 0.01

            wait_for(
                lambda: float(
                    wallet_api.balance().get("data", {}).get("availableBalance", 0)
                )
                >= expected_min,
                timeout=config["async_wait"]["default_timeout"],
                description="wallet balance after recharge",
            )
            assert_engine.assert_ledger_exists(user_id, "RECHARGE", biz_order_no=order_no)

        with allure.step("支付回调幂等验证"):
            idempotency_validator.simulate_duplicate_callback(
                order_no,
                amount=td["recharge_amount"],
                third_order_no=ctx.get("third_order_no", f"DUP_{uuid.uuid4().hex[:8]}"),
            )

        with allure.step("重置赛事种子数据"):
            db_client.execute(
                """
                UPDATE match_info SET match_status = 0, bet_status = 0,
                       home_score = 0, away_score = 0
                WHERE id = %s
                """,
                (td["match_id"],),
            )
            db_client.execute(
                """
                UPDATE odds_info SET status = 0, odds = 2.1500
                WHERE match_id = %s AND id = %s
                """,
                (td["match_id"], td["odds_id"]),
            )

        with allure.step("获取赔率并体育下注"):
            odds = sports_api.get_odds(td["match_id"])
            assert odds["code"] == 0
            bet = sports_api.bet(td["bet_stake"])
            assert bet["code"] == 0
            bet_order_no = ctx.bet_order_no
            assert_engine.assert_ledger_exists(user_id, "SPORT_BET", biz_order_no=bet_order_no)

        with allure.step("推送赛果并等待结算"):
            sports_api.result_callback(td["match_id"], home_score=2, away_score=1)
            time.sleep(2)

            def _settled() -> bool:
                row = db_client.fetch_one(
                    "SELECT status FROM bet_order WHERE order_no = %s",
                    (bet_order_no,),
                )
                return bool(row and row["status"] == 2)

            wait_for(
                _settled,
                timeout=config["async_wait"]["settlement_timeout"],
                interval=config["async_wait"]["default_interval"],
                description="bet_order SETTLED",
            )

        with allure.step("校验订单状态与账变"):
            order = assert_engine.assert_bet_order_settled(bet_order_no)
            allure.attach(str(order), "bet_order", allure.attachment_type.JSON)
            assert_engine.assert_ledger_exists(user_id, "SPORT_SETTLE", min_count=1)
            assert_engine.assert_ledger_balance_consistency(user_id)

        with allure.step("校验 wallet_account 余额合理"):
            final = wallet_api.balance()
            assert final["code"] == 0
            available = float(final["data"]["availableBalance"])
            assert available >= 0

    @pytest.mark.smoke
    def test_json_smoke_cases_executable(self, test_user, ctx, wallet_api, case_parser, flow_engine):
        """Execute JSON smoke Wallet case via flow_engine + parser."""
        case = case_parser.filter(case_id="TC-WALLET-001")
        assert case, "TC-WALLET-001 missing from data/cases"
        with allure.step(case[0].id):
            flow_engine.run_test_case(case[0])
        bal = wallet_api.balance()
        assert bal.get("code") == 0

    def test_flow_engine_fail_fast(self, flow_engine):
        """Verify flow stops on first failure."""

        def ok():
            return "ok"

        def fail():
            raise RuntimeError("boom")

        flow_engine._steps.clear()
        flow_engine.add_step("ok", ok)
        flow_engine.add_step("fail", fail)
        flow_engine.add_step("never", lambda: "x")

        from common.exceptions import FlowStepError

        with pytest.raises(FlowStepError) as exc:
            flow_engine.run()
        assert exc.value.step == "fail"
