"""
体育模块 — SP-005 余额不足下注
"""

import pytest

from utils.assertions import expect_api_success
from utils.api_util import ApiUtil
from pages.sport_page import SportPage


@pytest.mark.sport
def test_sp005_insufficient_balance(
    authenticated_page,
    sport_page: SportPage,
    api_client: ApiUtil,
    user_id: int,
    page,
):
    """用例编号：SP-005 — 超额下注应失败且留在体育页。"""
    balance = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    excessive = max(balance + 10000, 999999)

    sport_page.open()
    sport_page.select_football_filter()
    sport_page.select_first_match()
    sport_page.select_first_available_odd()
    sport_page.set_stake(excessive)
    sport_page.confirm_bet_button.click()

    sport_page.wait_for_error_message()
    assert "/sports" in page.url
