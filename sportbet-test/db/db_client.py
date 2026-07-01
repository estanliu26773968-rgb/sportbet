"""Safe MySQL connection lifecycle with context manager."""

from __future__ import annotations

import logging
from contextlib import contextmanager
from typing import Any, Generator, Iterable

import pymysql
from pymysql.cursors import DictCursor

from utils.trace_util import get_trace_id

logger = logging.getLogger("sportbet-test.db")


class DBClient:
    def __init__(self, config: dict[str, Any]) -> None:
        self._config = {
            "host": config["host"],
            "port": int(config.get("port", 3306)),
            "user": config["user"],
            "password": config["password"],
            "database": config["database"],
            "charset": config.get("charset", "utf8mb4"),
            "cursorclass": DictCursor,
            "autocommit": False,
        }

    @contextmanager
    def connection(self) -> Generator[pymysql.connections.Connection, None, None]:
        conn = None
        try:
            conn = pymysql.connect(**self._config)
            logger.debug("DB connection opened trace=%s", get_trace_id())
            yield conn
            conn.commit()
        except Exception:
            if conn:
                conn.rollback()
            raise
        finally:
            if conn:
                conn.close()
                logger.debug("DB connection closed trace=%s", get_trace_id())

    def execute(self, sql: str, params: Iterable[Any] | None = None) -> int:
        with self.connection() as conn:
            with conn.cursor() as cur:
                logger.info("DB execute trace=%s sql=%s params=%s", get_trace_id(), sql, params)
                affected = cur.execute(sql, params)
                return affected

    def fetch_one(self, sql: str, params: Iterable[Any] | None = None) -> dict | None:
        with self.connection() as conn:
            with conn.cursor() as cur:
                logger.info("DB fetch_one trace=%s sql=%s params=%s", get_trace_id(), sql, params)
                cur.execute(sql, params)
                return cur.fetchone()

    def fetch_all(self, sql: str, params: Iterable[Any] | None = None) -> list[dict]:
        with self.connection() as conn:
            with conn.cursor() as cur:
                logger.info("DB fetch_all trace=%s sql=%s params=%s", get_trace_id(), sql, params)
                cur.execute(sql, params)
                return list(cur.fetchall())

    def scalar(self, sql: str, params: Iterable[Any] | None = None) -> Any:
        row = self.fetch_one(sql, params)
        if not row:
            return None
        return next(iter(row.values()))
