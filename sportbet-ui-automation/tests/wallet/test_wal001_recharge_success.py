"""
资金模块 — WAL-001 充值成功
"""

import pytest

from utils.assertions import expect_api_success, expect_balance_increased
from utils.api_util import ApiUtil
from utils.db_util import DbUtil
from pages.wallet_page import WalletPage
from pages.mock_pay_page import MockPayPage


@pytest.mark.wallet
def test_wal001_recharge_success(
    authenticated_page,
    wallet_page: WalletPage,
    mock_pay_page: MockPayPage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
    page,
):
    """用例编号：WAL-001 — 法币充值 + 模拟支付成功。"""
    amount = 100
    balance_before = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    ledger_before = db.count_ledger_by_user_and_biz_type(user_id, "RECHARGE", 10)

    wallet_page.open()
    wallet_page.create_fiat_recharge_order(amount)
    wallet_page.wait_for_success_message()

    mock_pay_page.simulate_success()
    page.wait_for_url("**/wallet**", timeout=15000)

    balance_after = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    expect_balance_increased(balance_before, balance_after, amount)

    ledger_after = db.count_ledger_by_user_and_biz_type(user_id, "RECHARGE", 10)
    assert ledger_after > ledger_before
