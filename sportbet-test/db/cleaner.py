"""Test data cleaner — purge user-scoped records before full flow."""

from __future__ import annotations

import logging

from db.db_client import DBClient

logger = logging.getLogger("sportbet-test.cleaner")


class DataCleaner:
    def __init__(self, db: DBClient) -> None:
        self.db = db

    def _delete_by_user(self, table: str, column: str, user_id: int) -> None:
        sql = f"DELETE FROM {table} WHERE {column} = %s"
        self.db.execute(sql, (user_id,))

    def _delete_bet_orders(self, user_id: int) -> None:
        order_ids = self.db.fetch_all(
            "SELECT id FROM bet_order WHERE user_id = %s", (user_id,)
        )
        for row in order_ids:
            self.db.execute("DELETE FROM bet_detail WHERE bet_order_id = %s", (row["id"],))
        self._delete_by_user("bet_order", "user_id", user_id)

    def _delete_casino_orders(self, user_id: int) -> None:
        orders = self.db.fetch_all(
            "SELECT id, order_no FROM casino_bet_order WHERE user_id = %s", (user_id,)
        )
        for row in orders:
            self.db.execute(
                "DELETE FROM casino_settlement WHERE order_no = %s", (row["order_no"],)
            )
        self._delete_by_user("casino_bet_order", "user_id", user_id)
        self._delete_by_user("casino_game_session", "user_id", user_id)

    def _delete_lottery_orders(self, user_id: int) -> None:
        chases = self.db.fetch_all(
            "SELECT chase_id FROM lottery_order WHERE user_id = %s AND chase_id IS NOT NULL",
            (user_id,),
        )
        for row in chases:
            chase_id = row.get("chase_id")
            if chase_id:
                self.db.execute(
                    "DELETE FROM lottery_chase WHERE chase_no = %s", (chase_id,)
                )
        self._delete_by_user("lottery_order", "user_id", user_id)

    def _delete_recharge_orders(self, user_id: int) -> None:
        orders = self.db.fetch_all(
            "SELECT order_no FROM recharge_order WHERE user_id = %s", (user_id,)
        )
        for row in orders:
            self.db.execute(
                "DELETE FROM payment_callback WHERE order_no = %s", (row["order_no"],)
            )
        self._delete_by_user("recharge_order", "user_id", user_id)

    def _reset_wallet_data(self, user_id: int) -> None:
        """Purge ledgers/freezes and reset balances; keep wallet_account shell."""
        self._delete_by_user("wallet_ledger", "user_id", user_id)
        self._delete_by_user("wallet_freeze", "user_id", user_id)
        self.db.execute(
            """
            UPDATE wallet_account
            SET available_balance = 0, frozen_balance = 0, version = 0
            WHERE user_id = %s
            """,
            (user_id,),
        )

    def _delete_activity(self, user_id: int) -> None:
        self._delete_by_user("activity_record", "user_id", user_id)
        self._delete_by_user("reward_record", "user_id", user_id)
        self._delete_by_user("check_in_record", "user_id", user_id)
        self._delete_by_user("turnover_statistics", "user_id", user_id)

    def _delete_withdraw_orders(self, user_id: int) -> None:
        self._delete_by_user("usdt_withdraw", "user_id", user_id)
        self._delete_by_user("usdt_recharge", "user_id", user_id)

    def _delete_slot_data(self, user_id: int) -> None:
        sessions = self.db.fetch_all(
            "SELECT id FROM slot_session WHERE user_id = %s", (user_id,)
        )
        for row in sessions:
            self.db.execute(
                "DELETE FROM slot_spin_record WHERE session_id = %s", (row["id"],)
            )
        self._delete_by_user("slot_session", "user_id", user_id)

    def _delete_agent_commission(self, user_id: int) -> None:
        self._delete_by_user("commission_record", "user_id", user_id)
        self._delete_by_user("agent_relation", "user_id", user_id)

    def clear_user_data(self, user_id: int) -> None:
        """Remove all transactional data for a user (keeps users row)."""
        logger.info("Clearing test data for user_id=%s", user_id)
        self._delete_bet_orders(user_id)
        self._delete_casino_orders(user_id)
        self._delete_lottery_orders(user_id)
        self._delete_slot_data(user_id)
        self._delete_recharge_orders(user_id)
        self._delete_withdraw_orders(user_id)
        self._delete_activity(user_id)
        self._delete_agent_commission(user_id)
        self._reset_wallet_data(user_id)
        logger.info("Cleared test data for user_id=%s", user_id)
