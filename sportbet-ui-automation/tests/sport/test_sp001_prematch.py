"""
体育模块 — SP-001 足球赛前下注
"""

import pytest

from utils.assertions import (
    expect_api_success,
    poll_balance_decreased,
    extract_order_no_from_message,
    verify_bet_order_in_db,
    verify_ledger_for_order,
)
from utils.api_util import ApiUtil
from utils.db_util import DbUtil
from pages.sport_page import SportPage


@pytest.mark.sport
def test_sp001_prematch_bet(
    authenticated_page,
    sport_page: SportPage,
    api_client: ApiUtil,
    db: DbUtil,
    user_id: int,
    page,
):
    """
    用例名称：足球赛前下注

    用例编号：SP-001

    下注流程：
        登录 → 选足球 → 选比赛 → 选盘口 → 输入金额 → 确认下注
        → 校验余额 → 校验 API 注单 → 校验 DB → 校验流水
    """
    balance_before = expect_api_success(api_client.get_balance(user_id))["availableBalance"]
    matches = expect_api_success(api_client.list_matches(sportType="FOOTBALL"))
    assert len(matches.get("records", [])) > 0

    # 优先使用种子数据中的英超「曼联 vs 利物浦」（matchId=50001，盘口稳定）
    # 若环境中名称不同，则回退到 API 列表第一场
    sport_page.open()
    seed_home, seed_away = "曼联", "利物浦"
    seed_item = sport_page.match_items.filter(has_text=seed_home).filter(has_text=seed_away)
    if seed_item.count() > 0:
        sport_page.select_match_by_teams(seed_home, seed_away)
    else:
        first = matches["records"][0]
        sport_page.select_match_by_teams(first["homeTeam"], first["awayTeam"])

    sport_page.select_first_available_odd()
    sport_page.place_single_bet(10)
    sport_page.wait_for_success_message("下注成功")

    msg = page.locator(".el-message--success").first.text_content() or ""
    order_no = extract_order_no_from_message(msg)
    assert order_no

    # 同步页面 token，轮询余额（下注冻结/扣款可能略延迟）
    api_client.sync_token_from_page(page)
    balance_after = poll_balance_decreased(api_client, user_id, balance_before, 10)

    orders = expect_api_success(api_client.get_sports_orders())
    assert any(o["orderNo"] == order_no for o in orders.get("records", []))

    verify_bet_order_in_db(db, order_no, 10)
    verify_ledger_for_order(db, order_no)
    assert db.count_bet_orders(user_id) > 0
