"""SQL query constants (maps user-facing names to actual schema)."""

from __future__ import annotations

ORDER_BY_NO = """
SELECT order_no, user_id, round_id, round_no, total_stake, win_amount, net_amount,
       status, settle_result, settle_areas_json, freeze_ledger_id, settle_ledger_id
FROM baccarat_bet_order
WHERE order_no = %s
"""

ROUND_BY_ID = """
SELECT id, table_id, round_no, status, result, banker_point, player_point,
       banker_pair, player_pair, lucky_six, cards_json
FROM baccarat_round
WHERE id = %s
"""

FREEZE_BY_ORDER = """
SELECT freeze_no, user_id, amount, status, biz_order_no
FROM wallet_freeze
WHERE biz_order_no = %s
ORDER BY id DESC
LIMIT 1
"""

SETTLE_LEDGER_BY_ORDER = """
SELECT id, biz_type, biz_order_no, direction, amount
FROM wallet_ledger
WHERE biz_order_no = %s AND biz_type = 'CASINO_SETTLE'
ORDER BY id DESC
LIMIT 1
"""

OUTBOX_FREEZE_COUNT = """
SELECT COUNT(*) AS cnt
FROM event_outbox
WHERE aggregate_id = %s AND event_type = 'WALLET_FREEZE'
"""

OUTBOX_SETTLE_COUNT = """
SELECT COUNT(*) AS cnt
FROM event_outbox
WHERE aggregate_id = %s AND event_type IN ('WALLET_SETTLE', 'CASINO_SETTLE')
"""

WALLET_BALANCE = """
SELECT available_balance
FROM wallet_account
WHERE user_id = %s AND account_type = 'FIAT' AND currency = 'CNY'
LIMIT 1
"""

CREDIT_WALLET = """
UPDATE wallet_account
SET available_balance = %s, frozen_balance = 0, updated_at = NOW()
WHERE user_id = %s AND account_type = 'FIAT' AND currency = 'CNY'
"""

ORDERS_BY_USER_ROUND = """
SELECT COUNT(*) AS cnt
FROM baccarat_bet_order
WHERE user_id = %s AND round_id = %s
"""
