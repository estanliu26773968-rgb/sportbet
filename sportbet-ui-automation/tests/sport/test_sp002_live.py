"""
体育模块 — SP-002 足球滚球下注
"""

import pytest

from utils.assertions import (
    expect_api_success,
    expect_balance_decreased,
    extract_order_no_from_message,
    verify_bet_order_in_db,
)
from utils.api_util import ApiUtil
from utils.db_util import DbUtil
from pages.sport_page import SportPage


@pytest.mark.sport
def test_sp002_live_bet(
    authenticated_page,
    sport_page: SportPage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
    page,
):
    """
    用例名称：足球滚球下注

    用例编号：SP-002

    说明：
        先 API 开球变滚球，再在页面 DEV 面板开球并下注
    """
    matches = expect_api_success(api_client.list_matches(sportType="FOOTBALL"))
    match = matches["records"][0]
    api_client.reset_match(match["matchId"])
    api_client.kickoff_match(match["matchId"], 0, 0)

    balance_before = expect_api_success(api_client.get_balance(user_id))["availableBalance"]

    sport_page.open()
    sport_page.select_match_by_teams(match["homeTeam"], match["awayTeam"])
    page.wait_for_timeout(1500)
    sport_page.kickoff_via_dev_panel()
    page.wait_for_timeout(1000)
    sport_page.select_first_available_odd()
    sport_page.place_single_bet(10)
    sport_page.wait_for_success_message("下注成功")

    msg = page.locator(".el-message--success").first.text_content() or ""
    order_no = extract_order_no_from_message(msg)
    assert order_no

    balance_after = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    expect_balance_decreased(balance_before, balance_after, 10)
    verify_bet_order_in_db(db, order_no, 10)
