"""HMAC signing aligned with SportBet callback verification."""

from __future__ import annotations

import hashlib
import hmac
import time


def hmac_sha256(api_key: str, content: str) -> str:
    return hmac.new(api_key.encode(), content.encode(), hashlib.sha256).hexdigest()


def plain_amount(value: str | float | int) -> str:
    text = str(value)
    if "." in text:
        text = text.rstrip("0").rstrip(".")
    return text or "0"


def payment_callback_sign(
    api_key: str,
    *,
    merchant_no: str,
    order_no: str,
    third_order_no: str,
    amount: str | float | int,
    status: str = "SUCCESS",
    timestamp: str | None = None,
) -> tuple[dict, str]:
    ts = timestamp or str(int(time.time() * 1000))
    amt = plain_amount(amount)
    content = (
        f"amount={amt}&merchantNo={merchant_no}&orderNo={order_no}"
        f"&status={status}&thirdOrderNo={third_order_no}&timestamp={ts}"
    )
    body = {
        "merchantNo": merchant_no,
        "orderNo": order_no,
        "thirdOrderNo": third_order_no,
        "amount": float(amt) if amt else 0,
        "status": status,
        "timestamp": ts,
        "sign": hmac_sha256(api_key, content),
    }
    return body, ts


def sportsbook_result_sign(
    api_key: str,
    *,
    match_id: int,
    home_score: int,
    away_score: int,
    status: str = "FINISHED",
    timestamp: str | None = None,
) -> tuple[dict, str]:
    ts = timestamp or str(int(time.time() * 1000))
    content = f"awayScore={away_score}&homeScore={home_score}&matchId={match_id}&status={status}&timestamp={ts}"
    body = {
        "matchId": match_id,
        "homeScore": home_score,
        "awayScore": away_score,
        "status": status,
        "timestamp": ts,
        "sign": hmac_sha256(api_key, content),
    }
    return body, ts
