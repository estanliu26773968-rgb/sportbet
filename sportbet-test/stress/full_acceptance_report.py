#!/usr/bin/env python3
"""Full post-fix acceptance: concurrency, idempotency, settlement, risk_case, limit, reconcile, prometheus."""
import json
import time
import uuid
import requests
import pymysql
import redis
from concurrent.futures import ThreadPoolExecutor

BASE = "http://localhost:8080"
MYSQL = dict(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
             database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)
REDIS = dict(host="127.0.0.1", port=6530, db=0, decode_responses=True)


def db():
    return pymysql.connect(**MYSQL)


def reg(device_id=None):
    u = f"acc_{uuid.uuid4().hex[:8]}"
    p = "Abc12345"
    s = requests.Session()
    s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    if device_id:
        s.headers["X-Device-Id"] = device_id
    s.post(f"{BASE}/api/auth/register", json={
        "username": u, "password": p,
        "phone": f"139{uuid.uuid4().int % 10**8:08d}",
        "deviceId": device_id or f"dev-{uuid.uuid4().hex[:8]}"
    }, timeout=15)
    r = s.post(f"{BASE}/api/auth/login", json={"account": u, "password": p}, timeout=15).json()
    if r.get("code") != 0:
        raise RuntimeError(r)
    s.headers["Authorization"] = "Bearer " + r["data"]["accessToken"]
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT id FROM users WHERE username=%s", (u,))
    uid = cur.fetchone()["id"]
    conn.close()
    return s, uid, u


def fund(uid, bal):
    conn = db()
    cur = conn.cursor()
    cur.execute(
        "UPDATE wallet_account SET available_balance=%s, frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'",
        (bal, uid))
    conn.commit()
    conn.close()


def get_open_match(s):
    r = s.get(f"{BASE}/api/sportsbook/match/list", params={"pageNum": 1, "pageSize": 20, "matchStatus": "NOT_STARTED"},
              timeout=15).json()
    if r.get("code") != 0 or not r["data"]["records"]:
        r = s.get(f"{BASE}/api/sportsbook/match/list", params={"pageNum": 1, "pageSize": 20}, timeout=15).json()
    matches = r["data"]["records"]
    for m in matches:
        if m.get("betStatus") == "OPEN" or m.get("betStatus") == 1:
            return m["matchId"]
    return matches[0]["matchId"] if matches else 50002


def bet(s, match_id, stake, idem, device_id=None):
    o = s.get(f"{BASE}/api/sportsbook/odds/{match_id}", timeout=15).json()
    if o.get("code") != 0:
        return o
    leg = o["data"][0]
    body = {
        "betType": "PRE_MATCH", "totalStake": stake, "idempotentKey": idem,
        "selections": [{"oddsId": leg["oddsId"], "oddsValue": leg["odds"], "oddsVersion": leg["version"]}]
    }
    if device_id:
        body["deviceId"] = device_id
    return s.post(f"{BASE}/api/sportsbook/bet", json=body, timeout=30).json()


def run_concurrent(n, stake, bal):
    s, uid, u = reg()
    fund(uid, bal)
    match_id = get_open_match(s)
    rs = list(ThreadPoolExecutor(n).map(
        lambda i: bet(s, match_id, stake, f"c-{uuid.uuid4().hex[:10]}"), range(n)))
    succ = [r for r in rs if r.get("code") == 0]
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT available_balance, frozen_balance FROM wallet_account WHERE user_id=%s AND account_type='FIAT'", (uid,))
    wal = cur.fetchone()
    cur.execute("SELECT COUNT(*) c, COALESCE(SUM(total_stake),0) stake FROM bet_order WHERE user_id=%s", (uid,))
    ord_ = cur.fetchone()
    cur.execute("SELECT idempotent_key, COUNT(*) c FROM bet_order WHERE user_id=%s GROUP BY idempotent_key HAVING c>1", (uid,))
    dup = cur.fetchall()
    conn.close()
    max_ok = int(bal // stake)
    return {
        "user": u, "matchId": match_id, "concurrent": n, "balance": bal, "stake": stake,
        "api_success": len(succ), "max_allowed": max_ok, "wallet": wal, "orders": ord_,
        "dup_idempotent": dup,
        "pass": len(succ) <= max_ok and float(wal["frozen_balance"]) <= bal and len(dup) == 0,
        "codes": {str(r.get("code")): sum(1 for x in rs if str(x.get("code")) == str(r.get("code"))) for r in rs}
    }


def idem_test(n=20):
    s, uid, u = reg()
    fund(uid, 5000)
    match_id = get_open_match(s)
    key = f"fix-idem-{uuid.uuid4().hex[:8]}"
    rs = list(ThreadPoolExecutor(n).map(lambda _: bet(s, match_id, 10, key), range(n)))
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT COUNT(*) c FROM bet_order WHERE user_id=%s AND idempotent_key=%s", (uid, key))
    c = cur.fetchone()["c"]
    conn.close()
    return {"user": u, "idem_key": key, "orders": c, "api_success": sum(1 for r in rs if r.get("code") == 0), "pass": c <= 1}


def settlement_test():
    s, uid, u = reg()
    fund(uid, 5000)
    match_id = get_open_match(s)
    o = s.get(f"{BASE}/api/sportsbook/odds/{match_id}", timeout=15).json()
    leg = o["data"][0]
    odds_id = leg["oddsId"]
    r = bet(s, match_id, 50, f"settle-{uuid.uuid4().hex[:8]}")
    if r.get("code") != 0:
        return {"pass": False, "error": "bet failed", "response": r}
    order_no = r["data"]["orderNo"]
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT state, total_liability FROM exposure_reservation WHERE biz_order_no=%s", (order_no,))
    exp_before = cur.fetchone()
    cur.execute("SELECT current_exposure, reserved_exposure FROM market_exposure WHERE odds_id=%s LIMIT 1", (odds_id,))
    mkt_before = cur.fetchone()
    conn.close()

    fin = requests.post(f"{BASE}/dev/sportsbook/simulator/match/{match_id}/finish",
                        json={"homeScore": 2, "awayScore": 0, "status": "FINISHED"},
                        headers={"Content-Type": "application/json", "X-Tenant-Id": "1"}, timeout=30).json()
    for _ in range(15):
        time.sleep(1)
        conn = db()
        cur = conn.cursor()
        cur.execute("SELECT status, settle_result FROM bet_order WHERE order_no=%s", (order_no,))
        ord_ = cur.fetchone()
        cur.execute("SELECT state FROM exposure_reservation WHERE biz_order_no=%s", (order_no,))
        exp_after = cur.fetchone()
        cur.execute("SELECT current_exposure, reserved_exposure FROM market_exposure WHERE odds_id=%s LIMIT 1", (odds_id,))
        mkt_after = cur.fetchone()
        conn.close()
        if ord_ and ord_.get("status") == 2:  # SETTLED
            break
    pass_ = (ord_ and ord_.get("status") == 2
             and exp_after and exp_after.get("state") == "SETTLED")
    return {
        "user": u, "orderNo": order_no, "matchId": match_id, "oddsId": odds_id,
        "finish": fin.get("code"), "order": ord_, "exp_before": exp_before, "exp_after": exp_after,
        "mkt_before": mkt_before, "mkt_after": mkt_after, "pass": pass_
    }


def risk_case_multi_device():
    device = f"shared-dev-{uuid.uuid4().hex[:6]}"
    users = []
    uids = []
    for _ in range(4):
        s, uid, u = reg(device_id=device)
        fund(uid, 5000)
        users.append((s, uid, u))
        uids.append(uid)
    conn = db()
    cur = conn.cursor()
    for uid in uids:
        cur.execute(
            "INSERT INTO user_device_log (id, tenant_id, user_id, device_id, last_seen, created_at) "
            "VALUES (%s, 1, %s, %s, NOW(), NOW())",
            (int(uuid.uuid4().int % 10**15), uid, device))
    conn.commit()
    conn.close()
    match_id = get_open_match(users[0][0])
    before = db().cursor()
    before.execute("SELECT COUNT(*) c FROM risk_case")
    cnt_before = before.fetchone()["c"]
    before.connection.close()
    hits = []
    for s, uid, u in users:
        r = bet(s, match_id, 10, f"risk-{uuid.uuid4().hex[:8]}", device_id=device)
        hits.append({"user": u, "code": r.get("code"), "decision": r.get("message")})
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT COUNT(*) c FROM risk_case WHERE created_at >= DATE_SUB(NOW(), INTERVAL 5 MINUTE)")
    recent = cur.fetchone()["c"]
    cur.execute("SELECT COUNT(*) c FROM risk_decision_log WHERE create_time >= DATE_SUB(NOW(), INTERVAL 5 MINUTE)")
    logs = cur.fetchone()["c"]
    cur.execute(
        "SELECT case_no, hit_rules_json, status FROM risk_case ORDER BY id DESC LIMIT 3")
    cases = cur.fetchall()
    conn.close()
    return {
        "deviceId": device, "bets": hits, "risk_case_new_5min": recent,
        "decision_logs_5min": logs, "latest_cases": cases,
        "pass": recent >= 1 and logs >= 4
    }


def limit_4003_test():
    s, uid, u = reg()
    fund(uid, 100000)
    match_id = get_open_match(s)
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT id FROM user_limit_config WHERE user_id=%s AND currency='CNY'", (uid,))
    row = cur.fetchone()
    if row:
        cur.execute("UPDATE user_limit_config SET daily_bet_limit=30, single_bet_limit=30 WHERE user_id=%s AND currency='CNY'", (uid,))
    else:
        cur.execute(
            "INSERT INTO user_limit_config (id, tenant_id, user_id, currency, daily_bet_limit, daily_loss_limit, "
            "daily_profit_limit, single_bet_limit, single_parlay_limit, status, created_at, updated_at) "
            "VALUES (%s, 1, %s, 'CNY', 30, 999999, 999999, 30, 999999, 1, NOW(), NOW())",
            (int(time.time() * 1000), uid))
    conn.commit()
    conn.close()
    r = bet(s, match_id, 50, f"lim-{uuid.uuid4().hex[:8]}")
    return {"user": u, "code": r.get("code"), "message": r.get("message"), "pass": r.get("code") == 4003}


def reconcile_test():
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT tenant_id, odds_id, current_exposure, reserved_exposure, max_exposure, version "
                "FROM market_exposure ORDER BY updated_at DESC LIMIT 1")
    row = cur.fetchone()
    conn.close()
    if not row:
        return {"pass": False, "error": "no market_exposure"}
    rds = redis.Redis(**REDIS)
    key = f"market:exposure:{row['tenant_id']}:{row['odds_id']}"
    rds.hset(key, mapping={"current": "99999.00", "reserved": "88888.00", "max": str(row["max_exposure"]), "version": "0"})
    before = db().cursor()
    before.execute("SELECT COUNT(*) c FROM risk_reconcile_log")
    cnt_before = before.fetchone()["c"]
    before.connection.close()

    # invoke reconcile via internal service: trigger scheduled job logic using admin if available, else direct SQL check after manual service call
    # Use dev-style: call ExposureReconcileService through POST if admin token exists; fallback run SQL-only verify after corrupt
    admin = None
    for acct, pwd in [("test001", "Abc12345"), ("admin", "admin123"), ("operator001", "Abc12345")]:
        ar = requests.post(f"{BASE}/api/admin/auth/login",
                           json={"username": acct, "password": pwd},
                           headers={"Content-Type": "application/json", "X-Tenant-Id": "1"}, timeout=10).json()
        if ar.get("code") == 0:
            admin = ar
            break
    fixed = None
    rr = requests.post(f"{BASE}/dev/risk/exposure/reconcile?autoFix=true",
                       headers={"X-Tenant-Id": "1"}, timeout=30).json()
    fixed = rr
    if admin and admin.get("code") == 0:
        tok = admin["data"]["accessToken"]
        rr = requests.post(f"{BASE}/api/admin/risk/exposure/reconcile?autoFix=true",
                           headers={"Authorization": f"Bearer {tok}", "X-Tenant-Id": "1"}, timeout=30).json()
        fixed = rr
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT COUNT(*) c FROM risk_reconcile_log WHERE created_at >= DATE_SUB(NOW(), INTERVAL 2 MINUTE)")
    new_logs = cur.fetchone()["c"]
    cur.execute("SELECT auto_fixed, fix_action, diff_amount FROM risk_reconcile_log ORDER BY id DESC LIMIT 1")
    last = cur.fetchone()
    conn.close()
    snap = rds.hgetall(key)
    restored = (float(snap.get("current", 0)) == float(row["current_exposure"])
                and float(snap.get("reserved", 0)) == float(row["reserved_exposure"]))
    return {
        "marketKey": key, "admin_reconcile": fixed, "new_logs": new_logs, "last_log": last,
        "redis_after": snap, "redis_restored": restored,
        "pass": new_logs >= 1 and restored
    }


def wallet_exposure_sql():
    conn = db()
    cur = conn.cursor()
    cur.execute("""
        SELECT w.user_id, w.available_balance, w.frozen_balance,
               COALESCE(SUM(bo.total_stake),0) AS order_stake_sum
        FROM wallet_account w
        LEFT JOIN bet_order bo ON bo.user_id=w.user_id AND bo.status IN (1,2,3)
        WHERE w.account_type='FIAT' AND w.frozen_balance > 0
        GROUP BY w.user_id, w.available_balance, w.frozen_balance
        ORDER BY w.frozen_balance DESC LIMIT 10
    """)
    wallet_rows = cur.fetchall()
    cur.execute("""
        SELECT er.biz_order_no, er.state, er.total_liability, bo.total_stake, bo.status
        FROM exposure_reservation er
        JOIN bet_order bo ON bo.order_no=er.biz_order_no
        ORDER BY er.id DESC LIMIT 5
    """)
    exp_rows = cur.fetchall()
    conn.close()
    ok = all(float(r["frozen_balance"]) >= float(r["order_stake_sum"]) * 0.99 for r in wallet_rows)
    return {"wallet_vs_orders": wallet_rows, "exposure_reservations": exp_rows, "pass": ok}


def prometheus_test():
    pr = requests.get(f"{BASE}/actuator/prometheus", timeout=15)
    text = pr.text
    keys = ["market_exposure_current", "risk_block_count", "exposure_reserved_total"]
    return {
        "status": pr.status_code,
        "is_prometheus_text": text.strip().startswith("# HELP"),
        "metrics": {k: k in text for k in keys},
        "pass": pr.status_code == 200 and text.strip().startswith("# HELP") and all(k in text for k in keys)
    }


if __name__ == "__main__":
    report = {
        "concurrent_10": run_concurrent(10, 20, 100),
        "concurrent_50": run_concurrent(50, 20, 100),
        "idempotency": idem_test(20),
        "settlement": settlement_test(),
        "risk_case": risk_case_multi_device(),
        "limit_4003": limit_4003_test(),
        "reconcile": reconcile_test(),
        "wallet_exposure_sql": wallet_exposure_sql(),
        "prometheus": prometheus_test(),
    }
    report["all_pass"] = all(v.get("pass") for k, v in report.items() if isinstance(v, dict) and "pass" in v)
    print(json.dumps(report, ensure_ascii=False, indent=2, default=str))
