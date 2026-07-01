"""
数据库工具模块

作用：
    通过 pymysql 连接 SportBet MySQL，校验注单、余额、资金流水等与 UI/API 一致。

设计思路：
    UI 自动化不仅要「页面能点」，还要「数据正确」；
    因此在关键用例中查询 bet_order、lottery_order、wallet_ledger 等表。

维护人：
    SportBet Automation
"""

from typing import Any

import pymysql
from pymysql.cursors import DictCursor

from utils.config import config
from utils.logger import logger


class DbUtil:
    """
    数据库访问类

    功能：
        - 查询用户 ID、钱包余额
        - 统计/查询体育、彩票注单
        - 查询资金流水
    """

    def __init__(self) -> None:
        # 每次实例化建立连接；pytest fixture 在用例结束后 close
        self._conn = pymysql.connect(
            host=config.db_host,
            port=config.db_port,
            user=config.db_user,
            password=config.db_password,
            database=config.db_name,
            charset="utf8mb4",
            cursorclass=DictCursor,
            autocommit=True,
        )
        logger.info("数据库已连接 %s:%s/%s", config.db_host, config.db_port, config.db_name)

    def query(self, sql: str, params: tuple[Any, ...] | None = None) -> list[dict[str, Any]]:
        """
        执行查询 SQL

        参数：
            sql：SQL 语句（使用 %s 占位符）
            params：参数元组

        返回：
            字典列表，每行一个 dict
        """
        with self._conn.cursor() as cursor:
            cursor.execute(sql, params or ())
            return list(cursor.fetchall())

    def get_user_id_by_account(self, account: str) -> int | None:
        """
        根据账号查询用户 ID

        校验目的：
            确认测试账号在 users 表中存在，后续余额/注单查询依赖 user_id
        """
        rows = self.query(
            "SELECT id FROM users WHERE username = %s OR phone = %s OR email = %s LIMIT 1",
            (account, account, account),
        )
        if not rows:
            return None
        return int(rows[0]["id"])

    def get_wallet_balance(self, user_id: int) -> dict[str, float]:
        """
        查询法币 CNY 可用/冻结余额

        校验目的：
            与页面余额、API wallet/balance 返回值交叉验证
        """
        rows = self.query(
            "SELECT available_balance, frozen_balance FROM wallet_account "
            "WHERE user_id = %s AND currency = %s LIMIT 1",
            (user_id, "CNY"),
        )
        if not rows:
            return {"available": 0.0, "frozen": 0.0}
        return {
            "available": float(rows[0]["available_balance"]),
            "frozen": float(rows[0]["frozen_balance"]),
        }

    def count_bet_orders(self, user_id: int) -> int:
        """统计用户体育注单总数（用于重复下注等场景）。"""
        rows = self.query("SELECT COUNT(*) AS cnt FROM bet_order WHERE user_id = %s", (user_id,))
        return int(rows[0]["cnt"])

    def get_bet_order(self, order_no: str) -> dict[str, Any] | None:
        """
        按订单号查询体育注单

        校验目的：
            UI 下注成功后，bet_order 表应有对应记录且金额正确
        """
        rows = self.query("SELECT * FROM bet_order WHERE order_no = %s LIMIT 1", (order_no,))
        return rows[0] if rows else None

    def count_lottery_orders(self, user_id: int, since_minutes: int = 5) -> int:
        """统计最近一段时间内彩票注单数量（包号导入批量校验）。"""
        rows = self.query(
            "SELECT COUNT(*) AS cnt FROM lottery_order "
            "WHERE user_id = %s AND created_at >= NOW() - INTERVAL %s MINUTE",
            (user_id, since_minutes),
        )
        return int(rows[0]["cnt"])

    def get_lottery_orders_since(self, user_id: int, since_minutes: int = 5) -> list[dict[str, Any]]:
        """查询最近一段时间彩票注单明细。"""
        return self.query(
            "SELECT * FROM lottery_order "
            "WHERE user_id = %s AND created_at >= NOW() - INTERVAL %s MINUTE "
            "ORDER BY created_at DESC",
            (user_id, since_minutes),
        )

    def get_ledger_by_biz_order(self, biz_order_no: str) -> list[dict[str, Any]]:
        """
        按业务单号查询资金流水

        校验目的：
            下注/充值/提现后 wallet_ledger 应有对应 biz_order_no 记录
        """
        return self.query(
            "SELECT * FROM wallet_ledger WHERE biz_order_no = %s ORDER BY created_at DESC",
            (biz_order_no,),
        )

    def count_ledger_by_user_and_biz_type(
        self, user_id: int, biz_type: str, since_minutes: int = 10
    ) -> int:
        """统计某业务类型流水条数（如 RECHARGE、WITHDRAW）。"""
        rows = self.query(
            "SELECT COUNT(*) AS cnt FROM wallet_ledger "
            "WHERE user_id = %s AND biz_type = %s "
            "AND created_at >= NOW() - INTERVAL %s MINUTE",
            (user_id, biz_type, since_minutes),
        )
        return int(rows[0]["cnt"])

    def sanitize_sports_odds(self) -> int:
        """
        修复会导致 /sportsbook/odds 接口 9999 的脏数据

        背景：
            后端 MarketType 枚举不支持 market_type='MONEYLINE'，
            只支持 MONEYLINE_HOME / MONEYLINE_AWAY 等；
            脏数据会使 getOdds 抛 IllegalArgumentException → 前端无 .odd-btn

        返回：
            修复/删除的行数
        """
        # 将 MONEYLINE 映射为后端可识别的玩法编码
        self.query(
            "UPDATE odds_info SET market_type = 'MONEYLINE_HOME' "
            "WHERE market_type = 'MONEYLINE' AND selection = 'HOME'"
        )
        self.query(
            "UPDATE odds_info SET market_type = 'MONEYLINE_AWAY' "
            "WHERE market_type = 'MONEYLINE' AND selection = 'AWAY'"
        )
        # 仍无法识别的 MONEYLINE 行直接删除，避免阻塞整场比赛盘口查询
        before = self.query("SELECT COUNT(*) AS cnt FROM odds_info WHERE market_type = 'MONEYLINE'")
        cnt = int(before[0]["cnt"])
        if cnt:
            self.query("DELETE FROM odds_info WHERE market_type = 'MONEYLINE'")
            logger.warning("已删除 %d 条非法 MONEYLINE 盘口数据", cnt)
        return cnt

    def close(self) -> None:
        """关闭数据库连接，释放资源。"""
        if self._conn:
            self._conn.close()
            logger.info("数据库连接已关闭")
