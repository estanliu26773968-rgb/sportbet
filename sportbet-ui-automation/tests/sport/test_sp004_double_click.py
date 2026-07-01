"""
体育模块 — SP-004 重复点击下注
"""

import pytest

from utils.assertions import expect_api_success
from utils.api_util import ApiUtil
from utils.db_util import DbUtil
from pages.sport_page import SportPage


@pytest.mark.sport
def test_sp004_double_click(
    authenticated_page,
    sport_page: SportPage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
):
    """用例编号：SP-004 — 重复点击不应产生多笔注单。"""
    count_before = db.count_bet_orders(user_id)

    sport_page.open()
    sport_page.select_football_filter()
    sport_page.select_first_match()
    sport_page.select_first_available_odd()
    sport_page.set_stake(10)

    sport_page.confirm_bet_button.click()
    try:
        sport_page.confirm_bet_button.click(force=True, timeout=500)
    except Exception:
        pass

    sport_page.wait_for_success_message("下注成功")

    count_after = db.count_bet_orders(user_id)
    assert count_after - count_before <= 1

    orders = expect_api_success(api_client.get_sports_orders())
    assert len(orders.get("records", [])) > 0
