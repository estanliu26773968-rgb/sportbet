#!/usr/bin/env python3
"""Post-fix concurrent acceptance: balance 100, stake 20, 10/50 concurrent."""
import json, uuid, requests, pymysql
from concurrent.futures import ThreadPoolExecutor, as_completed

BASE = "http://localhost:8080"

def db():
    return pymysql.connect(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
                           database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)

def reg():
    u = f"fix_{uuid.uuid4().hex[:8]}"; p = "Abc12345"
    s = requests.Session(); s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    s.post(f"{BASE}/api/auth/register", json={"username": u, "password": p, "phone": f"139{uuid.uuid4().int%10**8:08d}"}, timeout=15)
    r = s.post(f"{BASE}/api/auth/login", json={"account": u, "password": p}, timeout=15).json()
    if r.get("code") != 0:
        raise RuntimeError(r)
    s.headers["Authorization"] = "Bearer " + r["data"]["accessToken"]
    conn = db(); cur = conn.cursor(); cur.execute("SELECT id FROM users WHERE username=%s", (u,)); uid = cur.fetchone()["id"]; conn.close()
    return s, uid, u

def fund(uid, bal):
    conn = db(); cur = conn.cursor()
    cur.execute("UPDATE wallet_account SET available_balance=%s, frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'", (bal, uid))
    conn.commit(); conn.close()

def bet(s, stake, idem):
    o = s.get(f"{BASE}/api/sportsbook/odds/50002", timeout=15).json()
    if o.get("code") != 0:
        return o
    leg = o["data"][0]
    return s.post(f"{BASE}/api/sportsbook/bet", json={
        "betType": "PRE_MATCH", "totalStake": stake, "idempotentKey": idem,
        "selections": [{"oddsId": leg["oddsId"], "oddsValue": leg["odds"], "oddsVersion": leg["version"]}]
    }, timeout=30).json()

def run_case(n, stake, bal):
    s, uid, u = reg(); fund(uid, bal)
    rs = list(ThreadPoolExecutor(n).map(lambda i: bet(s, stake, f"c-{uuid.uuid4().hex[:10]}"), range(n)))
    succ = [r for r in rs if r.get("code") == 0]
    conn = db(); cur = conn.cursor()
    cur.execute("SELECT available_balance, frozen_balance FROM wallet_account WHERE user_id=%s AND account_type='FIAT'", (uid,))
    wal = cur.fetchone()
    cur.execute("SELECT COUNT(*) c, COALESCE(SUM(total_stake),0) stake FROM bet_order WHERE user_id=%s", (uid,))
    ord = cur.fetchone()
    cur.execute("SELECT idempotent_key, COUNT(*) c FROM bet_order WHERE user_id=%s GROUP BY idempotent_key HAVING c>1", (uid,))
    dup = cur.fetchall()
    conn.close()
    max_ok = int(bal // stake)
    return {
        "user": u, "concurrent": n, "balance": bal, "stake": stake,
        "api_success": len(succ), "max_allowed": max_ok,
        "wallet": wal, "orders": ord, "dup_idempotent": dup,
        "pass": len(succ) <= max_ok and float(wal["frozen_balance"]) <= bal and len(dup) == 0,
        "codes": {str(r.get("code")): sum(1 for x in rs if str(x.get("code")) == str(r.get("code"))) for r in rs}
    }

def idem_case(n):
    s, uid, u = reg(); fund(uid, 5000)
    key = f"fix-idem-{uuid.uuid4().hex[:8]}"
    rs = list(ThreadPoolExecutor(n).map(lambda _: bet(s, 10, key), range(n)))
    conn = db(); cur = conn.cursor()
    cur.execute("SELECT COUNT(*) c FROM bet_order WHERE user_id=%s AND idempotent_key=%s", (uid, key)); c = cur.fetchone()["c"]
    conn.close()
    return {"user": u, "idem_key": key, "orders": c, "api_success": sum(1 for r in rs if r.get("code")==0), "pass": c <= 1}

if __name__ == "__main__":
    out = {"s10": run_case(10, 20, 100), "s50": run_case(50, 20, 100), "idem20": idem_case(20)}
    # prometheus check
    pr = requests.get(f"{BASE}/actuator/prometheus", timeout=10)
    out["prometheus"] = {"status": pr.status_code, "is_text": pr.text.strip().startswith("#") or "market_exposure" in pr.text[:500], "head": pr.text[:200]}
    print(json.dumps(out, ensure_ascii=False, indent=2, default=str))
