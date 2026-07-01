"""
断言与业务校验工具

作用：
    封装 API 成功判断、余额变化、数据库注单/流水校验等通用断言。

维护人：
    SportBet Automation
"""

import re
import time

from utils.db_util import DbUtil


def expect_api_success(body: dict, message: str = "API 应返回 code=0") -> dict:
    """
    校验 API 响应 code=0 并返回 data 字段

    参数：
        body：完整 API 响应 JSON
        message：失败时的提示语

    返回：
        body["data"]
    """
    assert body.get("code") == 0, f"{message}，实际 code={body.get('code')}, msg={body.get('message')}"
    return body.get("data") or {}


def expect_balance_decreased(before: float, after: float, amount: float, tolerance: float = 0.01) -> None:
    """校验余额减少量 >= 预期金额（允许浮点误差）。"""
    assert before - after >= amount - tolerance, f"余额应减少至少 {amount}，实际减少 {before - after}"


def poll_balance_decreased(
    api_client,
    user_id: int,
    before: float,
    amount: float,
    retries: int = 10,
    interval: float = 0.5,
) -> float:
    """
    轮询钱包余额直到减少达到预期（处理下注后异步入账）

    返回：
        满足条件时的 after 余额
    """
    after = before
    for _ in range(retries):
        body = api_client.get_balance(user_id)
        data = expect_api_success(body)
        after = float(data["availableBalance"])
        if before - after >= amount - 0.01:
            return after
        time.sleep(interval)
    expect_balance_decreased(before, after, amount)
    return after


def expect_balance_increased(before: float, after: float, amount: float, tolerance: float = 0.01) -> None:
    """校验余额增加量 >= 预期金额。"""
    assert after - before >= amount - tolerance, f"余额应增加至少 {amount}，实际增加 {after - before}"


def verify_bet_order_in_db(db: DbUtil, order_no: str, expected_stake: float) -> None:
    """
    校验体育注单写入 bet_order 表

    校验目的：
        UI 提示下注成功 ≠ 数据落库，必须查库确认金额一致
    """
    row = db.get_bet_order(order_no)
    assert row is not None, f"bet_order 中应存在订单 {order_no}"
    assert abs(float(row["total_stake"]) - expected_stake) < 0.02, (
        f"注单金额应为 {expected_stake}，实际 {row['total_stake']}"
    )


def verify_ledger_for_order(db: DbUtil, order_no: str) -> None:
    """
    校验存在关联资金流水

    校验目的：
        下注/充值会产生 wallet_ledger 记录，biz_order_no 关联业务单号
    """
    ledgers = db.get_ledger_by_biz_order(order_no)
    assert len(ledgers) > 0, f"wallet_ledger 中应存在 biz_order_no={order_no} 的流水"


def extract_order_no_from_message(text: str) -> str | None:
    """从 Element Plus 成功提示中提取订单号（中文「订单号 xxx」格式）。"""
    if not text:
        return None
    match = re.search(r"订单号\s*([A-Z0-9_-]+)", text, re.I) or re.search(
        r"orderNo[:\s]+([A-Z0-9_-]+)", text, re.I
    )
    return match.group(1) if match else None
