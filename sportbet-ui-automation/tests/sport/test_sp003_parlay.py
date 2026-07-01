"""
体育模块 — SP-003 串关下注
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
def test_sp003_parlay_bet(
    authenticated_page,
    sport_page: SportPage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
    page,
):
    """用例编号：SP-003 — 串关至少 2 场。"""
    balance_before = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    matches = expect_api_success(api_client.list_matches(sportType="FOOTBALL", pageSize=5))

    sport_page.open()
    sport_page.switch_to_parlay()

    for m in matches["records"][:2]:
        sport_page.select_match_by_teams(m["homeTeam"], m["awayTeam"])
        sport_page.select_first_available_odd()

    sport_page.set_stake(10)
    sport_page.confirm_parlay_button.click()
    sport_page.wait_for_success_message()

    msg = page.locator(".el-message--success").first.text_content() or ""
    order_no = extract_order_no_from_message(msg)
    assert order_no

    balance_after = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    expect_balance_decreased(balance_before, balance_after, 10)
    verify_bet_order_in_db(db, order_no, 10)
