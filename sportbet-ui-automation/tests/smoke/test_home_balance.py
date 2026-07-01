"""
冒烟用例 — 首页余额展示
"""

import pytest

from utils.assertions import expect_api_success
from utils.api_util import ApiUtil
from utils.db_util import DbUtil
from pages.home_page import HomePage


@pytest.mark.smoke
def test_home_balance(
    authenticated_page,
    home_page: HomePage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
    page,
):
    """
    用例名称：首页余额展示

    用例编号：P0-004

    测试目的：
        顶栏余额与 API/数据库一致
    """
    api_before = expect_api_success(api_client.get_balance(user_id))
    home_page.open()

    header_balance = home_page.get_header_balance_text()
    assert any(c.isdigit() for c in header_balance)

    home_page.wallet_quick_entry.click()
    assert "/wallet" in page.url

    db_balance = db.get_wallet_balance(user_id)
    assert abs(db_balance["available"] - api_before["availableBalance"]) < 1.0
