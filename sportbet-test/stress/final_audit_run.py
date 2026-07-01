#!/usr/bin/env python3
"""Final audit - actual verification only. Outputs d:/sport/docs/final-audit-evidence.json"""
from __future__ import annotations

import json
import sys
import time
import uuid
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import datetime, timedelta
from decimal import Decimal
from pathlib import Path

import pymysql
import redis
import requests

BASE = "http://localhost:8080"
DB = dict(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123", database="sportbet", charset="utf8mb4")
REDIS = dict(host="127.0.0.1", port=6530, db=0)
OUT = Path("d:/sport/docs/final-audit-evidence.json")


def db():
    return pymysql.connect(**DB, cursorclass=pymysql.cursors.DictCursor)


def login(account: str, password: str = "Abc12345") -> requests.Session:
    s = requests.Session()
    s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    r = s.post(f"{BASE}/api/auth/login", json={"account": account, "password": password}, timeout=15)
    data = r.json()
    if data.get("code") != 0:
        raise RuntimeError(f"login failed {account}: {data}")
    s.headers["Authorization"] = f"Bearer {data['data']['accessToken']}"
    return s


def register_user(prefix: str) -> tuple[requests.Session, int, str]:
    username = f"{prefix}_{uuid.uuid4().hex[:8]}"
    password = "Abc12345"
    s = requests.Session()
    s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    s.post(f"{BASE}/api/auth/register", json={
        "username": username, "password": password,
        "phone": f"139{uuid.uuid4().int % 10**8:08d}",
    }, timeout=15)
    s, _ = login(username, password), None
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT id FROM users WHERE username=%s", (username,))
    uid = cur.fetchone()["id"]
    conn.close()
    return s, uid, username


def fund(user_id: int, balance: float):
    conn = db()
    cur = conn.cursor()
    cur.execute(
        "UPDATE wallet_account SET available_balance=%s, frozen_balance=0 "
        "WHERE user_id=%s AND currency='CNY' AND account_type='FIAT'",
        (balance, user_id),
    )
    conn.commit()
    conn.close()


def get_odds(s: requests.Session, match_id=50001):
    r = s.get(f"{BASE}/api/sportsbook/odds/{match_id}", timeout=15).json()
    assert r.get("code") == 0, r
    return r["data"][0]


def place_bet(s, odds, stake, idem, device_id=None):
    body = {
        "betType": "PRE_MATCH", "totalStake": stake, "idempotentKey": idem,
        "selections": [{"oddsId": odds["oddsId"], "oddsValue": odds["odds"], "oddsVersion": odds["version"]}],
    }
    if device_id:
        body["deviceId"] = device_id
    r = requests.Session()
    r.headers.update(s.headers)
    resp = r.post(f"{BASE}/api/sportsbook/bet", json=body, timeout=30)
    return {"status": resp.status_code, "body": resp.json(), "idem": idem}


def q(sql, args=None):
    conn = db()
    cur = conn.cursor()
    cur.execute(sql, args or ())
    rows = cur.fetchall()
    conn.close()
    return rows


def redis_hgetall(pattern: str):
    r = redis.Redis(decode_responses=True, **REDIS)
    keys = sorted(r.keys(pattern))
    return {k: r.type(k) + ":" + (json.dumps(r.hgetall(k)) if r.type(k) == "hash" else str(r.get(k))) for k in keys[:20]}


evidence = {"timestamp": datetime.now().isoformat(), "features": {}, "scenarios": {}, "compile": {}}


# --- DB baseline ---
evidence["db_baseline"] = {
    "exposure_reservation": q("SELECT COUNT(*) n FROM exposure_reservation")[0]["n"],
    "risk_case": q("SELECT COUNT(*) n FROM risk_case")[0]["n"],
    "risk_reconcile_log": q("SELECT COUNT(*) n FROM risk_reconcile_log")[0]["n"],
    "tables_exposure": [list(r.values())[0] for r in q("SHOW TABLES LIKE '%%exposure%%'")],
    "tables_risk": [list(r.values())[0] for r in q("SHOW TABLES LIKE 'risk_%%'")],
}


# --- Scenario 1: balance 100, concurrent 50 stake 20 ---
try:
    s1, uid1, un1 = register_user("audit_s1")
    fund(uid1, 100.0)
    odds = get_odds(s1)
    idems = [f"s1-{uuid.uuid4().hex[:10]}" for _ in range(50)]

    def do_bet(idem):
        return place_bet(s1, odds, 20, idem)

    results = []
    with ThreadPoolExecutor(max_workers=50) as ex:
        futs = [ex.submit(do_bet, i) for i in idems]
        for f in as_completed(futs):
            results.append(f.result())

    accepted_stake = sum(
        20 for r in results if r["body"].get("code") == 0
    )
    frozen = q("SELECT frozen_balance, available_balance FROM wallet_account WHERE user_id=%s AND account_type='FIAT'", (uid1,))[0]
    orders = q("SELECT COUNT(*) c FROM bet_order WHERE user_id=%s AND created_at > DATE_SUB(NOW(), INTERVAL 5 MINUTE)", (uid1,))[0]["c"]
    evidence["scenarios"]["s1_concurrent_50"] = {
        "user": un1, "balance_set": 100, "api_success": sum(1 for r in results if r["body"].get("code") == 0),
        "accepted_stake_sum": accepted_stake, "wallet": frozen, "orders_5min": orders["c"],
        "pass": accepted_stake <= 100 and float(frozen["frozen_balance"]) <= 100,
        "sample_responses": results[:3],
    }
except Exception as e:
    evidence["scenarios"]["s1_concurrent_50"] = {"pass": False, "error": str(e)}


# --- Scenario 2: same idempotent key concurrent 20 ---
try:
    s2, uid2, un2 = register_user("audit_s2")
    fund(uid2, 5000.0)
    odds = get_odds(s2)
    idem = f"idem-fixed-{uuid.uuid4().hex[:8]}"
    with ThreadPoolExecutor(max_workers=20) as ex:
        results2 = list(ex.map(lambda _: place_bet(s2, odds, 10, idem), range(20)))
    reservations = q("SELECT COUNT(*) c FROM exposure_reservation WHERE idempotent_key=%s", (idem,))[0]["c"]
    orders2 = q("SELECT COUNT(*) c FROM bet_order WHERE user_id=%s AND created_at > DATE_SUB(NOW(), INTERVAL 5 MINUTE)", (uid2,))[0]["c"]
    evidence["scenarios"]["s2_idempotent_concurrent"] = {
        "idempotent_key": idem, "reservation_rows": reservations["c"], "orders": orders2["c"],
        "pass": reservations["c"] <= 1 and orders2["c"] <= 1,
        "api_codes": [r["body"].get("code") for r in results2],
    }
except Exception as e:
    evidence["scenarios"]["s2_idempotent_concurrent"] = {"pass": False, "error": str(e)}


# --- Scenario 3: market limit 1000 ---
try:
    odds_id = 50003
    q("DELETE FROM market_limit_config WHERE odds_id=%s", (odds_id,))
    conn = db(); cur = conn.cursor()
    cur.execute(
        "INSERT INTO market_limit_config (id, tenant_id, odds_id, market_max_exposure, market_max_payout, status) "
        "VALUES (%s, 1, %s, 1000, 5000, 1) ON DUPLICATE KEY UPDATE market_max_exposure=1000",
        (int(time.time() * 1000) % 10**15, odds_id),
    )
    conn.commit(); conn.close()
    s3, uid3, _ = register_user("audit_s3")
    fund(uid3, 50000.0)
    odds = get_odds(s3)
    hits = []
    for i in range(15):
        r = place_bet(s3, odds, 100, f"s3-{uuid.uuid4().hex[:8]}")
        hits.append(r["body"].get("code"))
        if r["body"].get("code") == 4003:
            break
    evidence["scenarios"]["s3_market_limit"] = {
        "market_max_exposure": 1000, "api_codes": hits,
        "pass": 4003 in hits,
        "last_response": hits[-1] if hits else None,
    }
except Exception as e:
    evidence["scenarios"]["s3_market_limit"] = {"pass": False, "error": str(e)}


# --- Scenario 4: RESERVED + wait scheduler (backdate created_at) ---
try:
    row = q("SELECT reservation_no, id FROM exposure_reservation WHERE state='RESERVED' ORDER BY id DESC LIMIT 1")
    if not row:
        s4, uid4, _ = register_user("audit_s4")
        fund(uid4, 500.0)
        odds = get_odds(s4)
        place_bet(s4, odds, 10, f"s4-{uuid.uuid4().hex[:8]}")
        row = q("SELECT reservation_no, id FROM exposure_reservation WHERE state='RESERVED' ORDER BY id DESC LIMIT 1")
    if row:
        conn = db(); cur = conn.cursor()
        cur.execute("UPDATE exposure_reservation SET created_at=DATE_SUB(NOW(), INTERVAL 6 MINUTE) WHERE id=%s", (row[0]["id"],))
        conn.commit(); conn.close()
        before = q("SELECT state, release_reason FROM exposure_reservation WHERE id=%s", (row[0]["id"],))[0]
        time.sleep(65)
        after = q("SELECT state, release_reason FROM exposure_reservation WHERE id=%s", (row[0]["id"],))[0]
        evidence["scenarios"]["s4_scheduler_ttl"] = {
            "reservation_no": row[0]["reservation_no"], "before": before, "after": after,
            "pass": after["state"] == "RELEASED" and (after.get("release_reason") or "").find("TTL") >= 0,
        }
    else:
        evidence["scenarios"]["s4_scheduler_ttl"] = {"pass": False, "error": "no RESERVED row"}
except Exception as e:
    evidence["scenarios"]["s4_scheduler_ttl"] = {"pass": False, "error": str(e)}


# --- Admin / Prometheus probes ---
try:
    r_prom = requests.get(f"{BASE}/actuator/prometheus", timeout=5)
    evidence["prometheus"] = {"status": r_prom.status_code, "sample": r_prom.text[:500] if r_prom.ok else r_prom.text[:200]}
except Exception as e:
    evidence["prometheus"] = {"error": str(e)}

try:
    r_rules = requests.get(f"{BASE}/api/admin/risk/rules", timeout=5)
    evidence["admin_rules_unauth"] = {"status": r_rules.status_code, "body": r_rules.text[:300]}
except Exception as e:
    evidence["admin_rules_unauth"] = {"error": str(e)}

# --- Redis snapshot ---
evidence["redis"] = {
    "market_exposure": redis_hgetall("market:exposure:*"),
    "exposure_idempotent_count": len(redis.Redis(decode_responses=True, **REDIS).keys("exposure:idempotent:*")),
}

# --- Latest exposure rows ---
evidence["db_latest"] = {
    "exposure_reservation": q("SELECT reservation_no, state, release_reason, total_liability FROM exposure_reservation ORDER BY id DESC LIMIT 3"),
    "market_exposure": q("SELECT odds_id, current_exposure, reserved_exposure, max_exposure FROM market_exposure ORDER BY id DESC LIMIT 3"),
    "risk_case": q("SELECT case_no, status, decision, hit_rules_json FROM risk_case ORDER BY id DESC LIMIT 3"),
    "risk_reconcile_log": q("SELECT reconcile_type, target_key, auto_fixed, diff_amount FROM risk_reconcile_log ORDER BY id DESC LIMIT 3"),
}

OUT.write_text(json.dumps(evidence, ensure_ascii=False, indent=2, default=str), encoding="utf-8")
print(json.dumps({"output": str(OUT), "scenarios": {k: v.get("pass") for k, v in evidence.get("scenarios", {}).items()}}, ensure_ascii=False))
