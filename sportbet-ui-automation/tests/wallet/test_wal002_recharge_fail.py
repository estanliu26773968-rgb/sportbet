"""
资金模块 — WAL-002 充值失败
"""

import pytest

from utils.assertions import expect_api_success
from utils.api_util import ApiUtil
from pages.wallet_page import WalletPage
from pages.mock_pay_page import MockPayPage


@pytest.mark.wallet
def test_wal002_recharge_fail(
    authenticated_page,
    wallet_page: WalletPage,
    mock_pay_page: MockPayPage,
    api_client: ApiUtil,
    user_id: int,
    page,
):
    """用例编号：WAL-002 — 模拟支付失败，余额不变。"""
    balance_before = expect_api_success(api_client.get_balance(user_id))["availableBalance"]

    wallet_page.open()
    wallet_page.create_fiat_recharge_order(50)
    wallet_page.wait_for_success_message()

    mock_pay_page.simulate_fail()
    page.wait_for_timeout(2000)

    balance_after = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    assert abs(balance_after - balance_before) < 1.0
