#!/usr/bin/env python3
"""
Market Exposure System 验收压测脚本
用法: python stress/exposure_acceptance.py [--base http://localhost:8080]
"""
from __future__ import annotations

import argparse
import json
import sys
import time
import uuid
from concurrent.futures import ThreadPoolExecutor, as_completed
from dataclasses import dataclass, field
from decimal import Decimal
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

import requests
import yaml

from db.db_client import DBClient


@dataclass
class TestReport:
    sections: dict = field(default_factory=dict)
    violations: list = field(default_factory=list)
    warnings: list = field(default_factory=list)
    passed: list = field(default_factory=list)


def load_config() -> dict:
    return yaml.safe_load((ROOT / "data/config.yaml").read_text(encoding="utf-8"))


def login(base: str, account: str, password: str) -> tuple[requests.Session, int | None]:
    s = requests.Session()
    s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    r = s.post(f"{base}/api/auth/login", json={"account": account, "password": password}, timeout=15)
    data = r.json()
    if data.get("code") != 0:
        raise RuntimeError(f"login failed: {data}")
    token = data["data"]["accessToken"]
    s.headers["Authorization"] = f"Bearer {token}"
    user_id = data["data"].get("userId") or data["data"].get("id")
    return s, user_id


def register_and_fund(base: str, db: DBClient, balance: float = 100.0) -> tuple[requests.Session, int, str]:
    username = f"exp_{uuid.uuid4().hex[:8]}"
    password = "Abc12345"
    s = requests.Session()
    s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    s.post(f"{base}/api/auth/register", json={
        "username": username, "password": password,
        "phone": f"138{uuid.uuid4().int % 10 ** 8:08d}",
    }, timeout=15)
    s, user_id = login(base, username, password)
    if not user_id:
        row = db.fetch_one("SELECT id FROM users WHERE username=%s", (username,))
        user_id = row["id"]
    db.execute(
        "UPDATE wallet_account SET available_balance=%s, frozen_balance=0 "
        "WHERE user_id=%s AND currency='CNY' AND account_type='FIAT'",
        (balance, user_id),
    )
    return s, user_id, username


def get_odds(s: requests.Session, base: str, match_id: int = 50001) -> dict:
    r = s.get(f"{base}/api/sportsbook/odds/{match_id}", timeout=15)
    data = r.json()
    assert data.get("code") == 0, data
    return data["data"][0]


def place_bet(s: requests.Session, base: str, odds: dict, stake: float, idem: str) -> dict:
    body = {
        "betType": "PRE_MATCH",
        "totalStake": stake,
        "idempotentKey": idem,
        "selections": [{
            "oddsId": odds["oddsId"],
            "oddsValue": odds["odds"],
            "oddsVersion": odds["version"],
        }],
    }
    r = s.post(f"{base}/api/sportsbook/bet", json=body, timeout=30)
    return {"status": r.status_code, "body": r.json(), "idem": idem}


def place_parlay(s: requests.Session, base: str, legs: list[dict], stake: float, idem: str) -> dict:
    body = {
        "betType": "PRE_MATCH",
        "stakeAmount": stake,
        "idempotentKey": idem,
        "legs": [{
            "oddsId": leg["oddsId"],
            "oddsValue": leg["odds"],
            "oddsVersion": leg["version"],
        } for leg in legs],
    }
    r = s.post(f"{base}/api/parlay/place", json=body, timeout=30)
    return {"status": r.status_code, "body": r.json(), "idem": idem}


def run_reconcile_sql(db: DBClient) -> dict:
    checks = {}
    checks["market_over_max"] = db.scalar(
        "SELECT COUNT(*) FROM market_exposure "
        "WHERE (current_exposure + reserved_exposure) > max_exposure + 0.0001"
    )
    checks["user_over_max"] = db.scalar(
        "SELECT COUNT(*) FROM user_exposure "
        "WHERE (current_exposure + reserved_exposure) > max_exposure + 0.0001"
    )
    checks["dup_idempotent"] = db.scalar(
        "SELECT COUNT(*) FROM ("
        "SELECT user_id, idempotent_key FROM exposure_reservation "
        "GROUP BY user_id, idempotent_key HAVING COUNT(*)>1) t"
    )
    checks["stale_reserved"] = db.scalar(
        "SELECT COUNT(*) FROM exposure_reservation "
        "WHERE state='RESERVED' AND expire_at < NOW() - INTERVAL 10 MINUTE"
    )
    checks["cancelled_not_released"] = db.scalar(
        "SELECT COUNT(*) FROM bet_order bo "
        "JOIN exposure_reservation er ON er.biz_order_no=bo.order_no "
        "WHERE bo.status=4 AND er.state<>'RELEASED'"
    )
    return checks


def wait_settle(db: DBClient, user_id: int, timeout: float = 20.0) -> None:
    deadline = time.time() + timeout
    while time.time() < deadline:
        pending = db.scalar(
            "SELECT COUNT(*) FROM bet_order WHERE user_id=%s AND status=0", (user_id,)
        )
        if pending == 0:
            return
        time.sleep(0.5)


def test_concurrent_oversell(
    s: requests.Session, base: str, db: DBClient, user_id: int, odds: dict,
    stake: float, concurrency: int, report: TestReport,
) -> None:
    tag = f"concurrent_{concurrency}_stake_{stake}"
    results = []

    def _one(i: int):
        idem = f"EXP_{concurrency}_{i}_{uuid.uuid4().hex[:8]}"
        return place_bet(s, base, odds, stake, idem)

    with ThreadPoolExecutor(max_workers=concurrency) as pool:
        futs = [pool.submit(_one, i) for i in range(concurrency)]
        for f in as_completed(futs):
            results.append(f.result())

    wait_settle(db, user_id, timeout=25)

    success = sum(1 for r in results if r["body"].get("code") == 0)
    limited = sum(1 for r in results if r["body"].get("code") == 4003)
    accepted = db.scalar(
        "SELECT COUNT(*) FROM bet_order WHERE user_id=%s AND status IN (1,2)", (user_id,)
    )
    balance = db.scalar(
        "SELECT available_balance FROM wallet_account "
        "WHERE user_id=%s AND currency='CNY' AND account_type='FIAT'", (user_id,)
    )
    checks = run_reconcile_sql(db)

    report.sections[tag] = {
        "requests": concurrency,
        "api_success": success,
        "api_limit_rejected": limited,
        "db_accepted_frozen": accepted,
        "wallet_balance": float(balance or 0),
        "reconcile": checks,
    }
    if checks["market_over_max"] or checks["user_over_max"]:
        report.violations.append(f"{tag}: exposure over max")
    elif checks["dup_idempotent"]:
        report.violations.append(f"{tag}: duplicate idempotent reservation")
    else:
        report.passed.append(tag)


def test_idempotent(s: requests.Session, base: str, db: DBClient, user_id: int, odds: dict, report: TestReport):
    idem = f"IDEM_{uuid.uuid4().hex[:12]}"
    seq_results = []
    for _ in range(10):
        seq_results.append(place_bet(s, base, odds, 10, idem))
        time.sleep(0.05)

    dup_count = db.scalar(
        "SELECT COUNT(*) FROM exposure_reservation WHERE user_id=%s AND idempotent_key=%s",
        (user_id, idem),
    )
    report.sections["idempotent_sequential"] = {
        "reservation_rows": dup_count,
        "api_codes": [r["body"].get("code") for r in seq_results],
    }
    if dup_count != 1:
        report.violations.append(f"idempotent: expected 1 reservation, got {dup_count}")
    else:
        report.passed.append("idempotent_sequential")

    idem2 = f"IDEM_CONC_{uuid.uuid4().hex[:12]}"
    with ThreadPoolExecutor(max_workers=10) as pool:
        futs = [pool.submit(place_bet, s, base, odds, 10, idem2) for _ in range(10)]
        conc = [f.result() for f in as_completed(futs)]
    dup2 = db.scalar(
        "SELECT COUNT(*) FROM exposure_reservation WHERE user_id=%s AND idempotent_key=%s",
        (user_id, idem2),
    )
    report.sections["idempotent_concurrent"] = {"reservation_rows": dup2}
    if dup2 != 1:
        report.violations.append(f"idempotent_concurrent: expected 1, got {dup2}")
    else:
        report.passed.append("idempotent_concurrent")


def test_exposure_limit(s: requests.Session, base: str, db: DBClient, user_id: int, odds: dict, report: TestReport):
    """压低 user max_exposure 验证 exposure 硬拦截"""
    exp_id = int(uuid.uuid4().int % 900000000000000000)
    db.execute(
        "INSERT INTO user_exposure (id, tenant_id, user_id, currency, max_exposure, "
        "current_exposure, reserved_exposure, settled_exposure, version) "
        "VALUES (%s, 1, %s, 'CNY', 50, 0, 0, 0, 0) "
        "ON DUPLICATE KEY UPDATE max_exposure=50, current_exposure=0, reserved_exposure=0, version=0",
        (exp_id, user_id),
    )
    r1 = place_bet(s, base, odds, 20, f"LIM1_{uuid.uuid4().hex[:8]}")
    r2 = place_bet(s, base, odds, 20, f"LIM2_{uuid.uuid4().hex[:8]}")
    liability = Decimal("20") * (Decimal(str(odds["odds"])) - Decimal("1"))
    report.sections["exposure_user_cap"] = {
        "liability_per_bet": float(liability),
        "bet1_code": r1["body"].get("code"),
        "bet2_code": r2["body"].get("code"),
    }
    if liability > 50:
        if r1["body"].get("code") == 4003:
            report.passed.append("exposure_user_cap_reject")
        else:
            report.violations.append("exposure_user_cap: bet1 should be rejected")
    db.execute(
        "UPDATE user_exposure SET max_exposure=200000 WHERE user_id=%s AND currency='CNY'", (user_id,)
    )


def test_parlay_liability(s: requests.Session, base: str, db: DBClient, user_id: int, report: TestReport):
    legs = []
    for mid in (50001, 50002):
        legs.append(get_odds(s, base, mid))
    stake = 20.0
    idem = f"PL_{uuid.uuid4().hex[:10]}"
    result = place_parlay(s, base, legs, stake, idem)
    total_odds = Decimal("1")
    for leg in legs:
        total_odds *= Decimal(str(leg["odds"]))
    expected_liab = float(Decimal(str(stake)) * (total_odds - Decimal("1")))
    row = db.fetch_one(
        "SELECT total_liability, leg_details_json FROM exposure_reservation "
        "WHERE user_id=%s AND idempotent_key=%s", (user_id, idem),
    )
    report.sections["parlay_liability"] = {
        "api_code": result["body"].get("code"),
        "expected_liability": round(expected_liab, 4),
        "db_liability": float(row["total_liability"]) if row else None,
        "exposure_integrated": row is not None,
    }
    if row is None:
        report.warnings.append("parlay: no exposure_reservation — 服务可能未部署 Exposure P1 代码")
    elif abs(float(row["total_liability"]) - expected_liab) > 0.01:
        report.violations.append("parlay liability mismatch")
    else:
        report.passed.append("parlay_liability_calc")


def detect_exposure_deployed(db: DBClient) -> bool:
    cnt = db.scalar("SELECT COUNT(*) FROM exposure_reservation")
    return cnt is not None


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base", default="http://localhost:8080")
    parser.add_argument("--account", default="")
    parser.add_argument("--password", default="Abc12345")
    args = parser.parse_args()

    cfg = load_config()
    db = DBClient(cfg["db"])
    report = TestReport()

    exposure_tables = db.scalar(
        "SELECT COUNT(*) FROM information_schema.tables "
        "WHERE table_schema='sportbet' AND table_name='exposure_reservation'"
    )
    report.sections["env"] = {"exposure_ddl": exposure_tables == 1, "base_url": args.base}

    if exposure_tables != 1:
        report.violations.append("exposure_reservation 表不存在，请先执行 33-init-market-exposure.sql")
        print(json.dumps(report.__dict__, indent=2, ensure_ascii=False))
        sys.exit(1)

    if args.account:
        s, user_id = login(args.base, args.account, args.password)
        if not user_id:
            row = db.fetch_one("SELECT id FROM users WHERE username=%s", (args.account,))
            user_id = row["id"] if row else None
        if not user_id:
            raise RuntimeError(f"cannot resolve user_id for {args.account}")
        db.execute(
            "UPDATE wallet_account SET available_balance=100, frozen_balance=0 "
            "WHERE user_id=%s AND currency='CNY' AND account_type='FIAT'", (user_id,),
        )
        username = args.account
    else:
        s, user_id, username = register_and_fund(args.base, db, balance=100.0)

    report.sections["env"]["user_id"] = user_id
    report.sections["env"]["username"] = username

    odds = get_odds(s, args.base, 50001)

    pre = run_reconcile_sql(db)
    report.sections["pre_reconcile"] = pre

    for n in (10, 50):
        test_concurrent_oversell(s, args.base, db, user_id, odds, stake=20, concurrency=n, report=report)

    test_idempotent(s, args.base, db, user_id, odds, report)
    test_exposure_limit(s, args.base, db, user_id, odds, report)
    test_parlay_liability(s, args.base, db, user_id, report)

    post = run_reconcile_sql(db)
    report.sections["post_reconcile"] = post

    out_path = ROOT / "stress" / "exposure_acceptance_result.json"
    out_path.write_text(json.dumps({
        "passed": report.passed,
        "violations": report.violations,
        "warnings": report.warnings,
        "sections": report.sections,
    }, indent=2, ensure_ascii=False), encoding="utf-8")

    print(json.dumps({
        "passed": len(report.passed),
        "violations": report.violations,
        "warnings": report.warnings,
        "result_file": str(out_path),
    }, indent=2, ensure_ascii=False))

    sys.exit(1 if report.violations else 0)


if __name__ == "__main__":
    main()
