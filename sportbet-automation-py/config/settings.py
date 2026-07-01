"""Runtime configuration for SportBet automation."""

from __future__ import annotations

from decimal import Decimal
from pathlib import Path

from config.env import env, env_int

PROJECT_ROOT = Path(__file__).resolve().parent.parent
DATA_DIR = PROJECT_ROOT / "data"
TESTCASES_JSON = DATA_DIR / "testcases.json"
ALLURE_RESULTS = PROJECT_ROOT / "reports" / "allure-results"

API_BASE_URL = env("SPORTBET_API_BASEURL", "http://localhost:8080")
API_TIMEOUT_SEC = env_int("SPORTBET_API_TIMEOUT_SEC", 30)

DB_HOST = env("SPORTBET_DB_HOST", "localhost")
DB_PORT = env_int("SPORTBET_DB_PORT", 3308)
DB_USER = env("SPORTBET_DB_USER", "sportbet")
DB_PASSWORD = env("SPORTBET_DB_PASSWORD", "sportbet123")
DB_NAME = env("SPORTBET_DB_DATABASE", "sportbet")

DEFAULT_TABLE_ID = env_int("SPORTBET_BACCARAT_TABLE_ID", 70001)
DEFAULT_WALLET_BALANCE = Decimal(env("SPORTBET_TEST_WALLET_BALANCE", "100000"))

SETTLEMENT_TIMEOUT_SEC = env_int("SPORTBET_TEST_SETTLEMENT_TIMEOUT_SEC", 90)
OUTCOME_RETRY_MAX = env_int("SPORTBET_TEST_OUTCOME_RETRY_MAX", 40)
POLL_INTERVAL_SEC = env_int("SPORTBET_TEST_POLL_INTERVAL_MS", 500) / 1000.0

# User spec: settlement wait; keep configurable for slow MQ
SETTLEMENT_WAIT_MAX_SEC = env_int("SPORTBET_SETTLEMENT_WAIT_MAX_SEC", SETTLEMENT_TIMEOUT_SEC)

DECIMAL_TOLERANCE = Decimal("0.0001")

# Logical table aliases (actual DB names documented in README)
TABLE_BACCARAT_ORDER = "baccarat_bet_order"
TABLE_WALLET_FREEZE = "wallet_freeze"
TABLE_WALLET_LEDGER = "wallet_ledger"
TABLE_EVENT_OUTBOX = "event_outbox"


def jdbc_config() -> dict:
    return {
        "host": DB_HOST,
        "port": DB_PORT,
        "user": DB_USER,
        "password": DB_PASSWORD,
        "database": DB_NAME,
        "charset": "utf8mb4",
        "autocommit": True,
    }
