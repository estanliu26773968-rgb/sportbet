"""Pytest fixtures for SportBet automation framework."""

from __future__ import annotations

import time
from pathlib import Path

import pytest
import yaml

from api.auth_api import AuthApi
from api.payment_api import PaymentApi
from api.sports_api import SportsApi
from api.wallet_api import WalletApi
from common.idempotency import IdempotencyValidator
from core.api_client import ApiClient
from core.context import clear_context, get_context
from db.cleaner import DataCleaner
from db.db_client import DBClient
from engine.assert_engine import AssertEngine
from engine.flow_engine import FlowEngine
from parser.case_parser import CaseParser
from simulator.match_simulator import MatchSimulator
from utils.logger import setup_logging
from utils.trace_util import clear_trace_id, new_trace_id

ROOT = Path(__file__).resolve().parent


def _load_config() -> dict:
    import os

    cfg_path = ROOT / "data" / "config.yaml"
    with cfg_path.open(encoding="utf-8") as f:
        cfg = yaml.safe_load(f)
    fixtures_rel = cfg.get("paths", {}).get("fixtures_defaults")
    if fixtures_rel:
        fixtures_path = ROOT / fixtures_rel
        if fixtures_path.exists():
            with fixtures_path.open(encoding="utf-8") as f:
                cfg["test_data"] = yaml.safe_load(f)
    if os.getenv("SPORTBET_API_URL"):
        cfg["api"]["base_url"] = os.getenv("SPORTBET_API_URL")
    if os.getenv("SPORTBET_DB_HOST"):
        cfg["db"]["host"] = os.getenv("SPORTBET_DB_HOST")
    if os.getenv("SPORTBET_DB_PORT"):
        cfg["db"]["port"] = int(os.getenv("SPORTBET_DB_PORT"))
    if os.getenv("SPORTBET_DB_USER"):
        cfg["db"]["user"] = os.getenv("SPORTBET_DB_USER")
    if os.getenv("SPORTBET_DB_PASSWORD"):
        cfg["db"]["password"] = os.getenv("SPORTBET_DB_PASSWORD")
    return cfg


@pytest.fixture(scope="session")
def config() -> dict:
    return _load_config()


@pytest.fixture(scope="session")
def db_client(config) -> DBClient:
    return DBClient(config["db"])


@pytest.fixture(scope="session")
def case_parser(config) -> CaseParser:
    rel = config["paths"]["cases_dir"]
    path = (ROOT / rel).resolve()
    return CaseParser(path)


@pytest.fixture
def trace_id():
    tid = new_trace_id()
    yield tid
    clear_trace_id()


@pytest.fixture
def ctx(trace_id):
    setup_logging()
    clear_context()
    context = get_context()
    context.set("trace_id", trace_id)
    yield context
    clear_context()


@pytest.fixture
def api_client(config, ctx) -> ApiClient:
    api_cfg = config["api"]
    return ApiClient(
        api_cfg["base_url"],
        timeout=api_cfg.get("timeout", 30),
        max_retries=api_cfg.get("max_retries", 3),
        retry_backoff=api_cfg.get("retry_backoff", 0.5),
    )


@pytest.fixture
def assert_engine(db_client) -> AssertEngine:
    return AssertEngine(db_client)


@pytest.fixture
def flow_engine(api_client, ctx, assert_engine) -> FlowEngine:
    return FlowEngine(api_client, ctx, assert_engine)


@pytest.fixture
def data_cleaner(db_client) -> DataCleaner:
    return DataCleaner(db_client)


@pytest.fixture
def auth_api(api_client, ctx) -> AuthApi:
    return AuthApi(api_client, ctx)


@pytest.fixture
def wallet_api(api_client, ctx) -> WalletApi:
    return WalletApi(api_client, ctx)


@pytest.fixture
def payment_api(api_client, ctx, config) -> PaymentApi:
    return PaymentApi(api_client, ctx, config["secrets"])


@pytest.fixture
def sports_api(api_client, ctx, config) -> SportsApi:
    return SportsApi(api_client, ctx, config["secrets"])


@pytest.fixture(scope="session", autouse=True)
def stop_match_scheduler(config):
    """Ensure background scheduler is off during pytest (manual trigger only)."""
    from core.api_client import ApiClient

    client = ApiClient(config["api"]["base_url"])
    try:
        client.post("/third/sportsbook/scheduler/stop", body={}, auth=False)
    except Exception:
        pass
    yield


@pytest.fixture
def match_simulator(api_client) -> MatchSimulator:
    return MatchSimulator(api_client)


@pytest.fixture
def idempotency_validator(api_client, db_client, config) -> IdempotencyValidator:
    return IdempotencyValidator(api_client, db_client, config["secrets"])


@pytest.fixture
def test_user(auth_api, data_cleaner, ctx, config):
    """Create ephemeral user; clean data if user already exists."""
    ts = str(int(time.time() * 1000))[-9:]
    username = f"py{ts}"
    password = config["test_data"]["password"]
    phone = f"138{ts[-8:]}"
    reg = auth_api.register(username, password, phone)
    assert reg.get("code") == 0, reg
    uid = ctx.user_id
    data_cleaner.clear_user_data(uid)
    login = auth_api.login()
    assert login.get("code") == 0, login
    yield ctx
    if uid:
        data_cleaner.clear_user_data(uid)
