"""
资金模块 — WAL-005 余额变化
"""

import pytest

from utils.assertions import expect_api_success, expect_balance_decreased
from utils.api_util import ApiUtil
from utils.db_util import DbUtil
from pages.lottery_page import LotteryPage


@pytest.mark.wallet
def test_wal005_balance_change(
    authenticated_page,
    lottery_page: LotteryPage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
):
    """用例编号：WAL-005 — 彩票投注后 API 与 DB 余额一致变化。"""
    api_before = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    db_before = db.get_wallet_balance(user_id)

    lottery_page.open()
    lottery_page.place_single_bet()
    lottery_page.wait_for_success_message("投注成功")

    api_after = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    db_after = db.get_wallet_balance(user_id)

    expect_balance_decreased(api_before, api_after, 2)
    assert abs(db_after["available"] - api_after) < 1.0
    assert abs(db_before["available"] - db_after["available"] - (api_before - api_after)) < 1.0
