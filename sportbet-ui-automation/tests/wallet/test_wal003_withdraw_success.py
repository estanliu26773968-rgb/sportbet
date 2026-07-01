"""
资金模块 — WAL-003 USDT 提现
"""

import pytest

from utils.assertions import expect_api_success
from utils.api_util import ApiUtil
from utils.db_util import DbUtil
from pages.wallet_page import WalletPage


@pytest.mark.wallet
def test_wal003_withdraw_success(
    authenticated_page,
    wallet_page: WalletPage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
    test_data: dict,
):
    """用例编号：WAL-003 — USDT 提款（需足够余额）。"""
    wallet_cfg = test_data["wallet"]
    balance_before = expect_api_success(api_client.get_balance(user_id))["availableBalance"]

    if balance_before < wallet_cfg["usdtWithdrawAmount"] + 1:
        pytest.skip("USDT 余额不足，跳过提现用例")

    wallet_page.open()
    wallet_page.submit_usdt_withdraw(
        wallet_cfg["usdtWithdrawAddress"],
        wallet_cfg["usdtWithdrawAmount"],
    )
    wallet_page.wait_for_success_message()

    ledger_count = db.count_ledger_by_user_and_biz_type(user_id, "WITHDRAW", 10)
    assert ledger_count > 0

    ledger = expect_api_success(api_client.get_ledger())
    assert any(
        "WITHDRAW" in r.get("bizType", "") or r.get("direction") == "OUT"
        for r in ledger.get("records", [])
    )
