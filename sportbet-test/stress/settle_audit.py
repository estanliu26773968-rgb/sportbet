#!/usr/bin/env python3
import json, uuid, time, requests, pymysql, redis

BASE = "http://localhost:8080"

def db():
    return pymysql.connect(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
                           database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)

def reg():
    u = f"settle_{uuid.uuid4().hex[:8]}"; p = "Abc12345"
    s = requests.Session(); s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    s.post(f"{BASE}/api/auth/register", json={"username": u, "password": p, "phone": f"139{uuid.uuid4().int%10**8:08d}"}, timeout=15)
    r = s.post(f"{BASE}/api/auth/login", json={"account": u, "password": p}, timeout=15).json()
    s.headers["Authorization"] = f"Bearer {r['data']['accessToken']}"
    conn = db(); cur = conn.cursor(); cur.execute("SELECT id FROM users WHERE username=%s", (u,)); uid = cur.fetchone()["id"]; conn.close()
    return s, uid

def fund(uid, bal):
    conn = db(); cur = conn.cursor()
    cur.execute("UPDATE wallet_account SET available_balance=%s, frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'", (bal, uid))
    conn.commit(); conn.close()

out = {}
s, uid = reg(); fund(uid, 5000)
o = s.get(f"{BASE}/api/sportsbook/odds/50001", timeout=15).json()["data"][0]
r = s.post(f"{BASE}/api/sportsbook/bet", json={
    "betType": "PRE_MATCH", "totalStake": 50, "idempotentKey": "set-"+uuid.uuid4().hex[:8],
    "selections": [{"oddsId": o["oddsId"], "oddsValue": o["odds"], "oddsVersion": o["version"]}]
}, timeout=30).json()
out["bet"] = r
order_no = r.get("data", {}).get("orderNo") if r.get("code") == 0 else None
time.sleep(2)
conn = db(); cur = conn.cursor()
if order_no:
    cur.execute("SELECT order_no, status FROM bet_order WHERE order_no=%s", (order_no,))
    out["order_before"] = cur.fetchone()
    cur.execute("SELECT reservation_no, state, total_liability FROM exposure_reservation WHERE biz_order_no=%s", (order_no,))
    out["res_before"] = cur.fetchone()
    cur.execute("SELECT odds_id, current_exposure, reserved_exposure FROM market_exposure WHERE odds_id=%s", (o["oddsId"],))
    out["market_before"] = cur.fetchone()
    match_id = 50001
    cur.execute("UPDATE match_info SET match_status=2, home_score=2, away_score=0 WHERE id=%s", (match_id,))
    cur.execute("UPDATE bet_detail SET result='WIN' WHERE order_no=%s", (order_no,))
    conn.commit()
    # trigger settle via internal - use admin resettle if we have token; else direct service via match scheduler simulation
    # Try admin login variants
    admin_tokens = []
    for acct, pwd in [("test001", "Abc12345"), ("admin", "admin123"), ("operator001", "Abc12345")]:
        ar = requests.post(f"{BASE}/api/admin/auth/login", json={"username": acct, "password": pwd}, timeout=10)
        if ar.status_code == 200 and ar.json().get("code") == 0:
            admin_tokens.append((acct, ar.json()["data"]["accessToken"]))
    out["admin_logins"] = [a[0] for a in admin_tokens]
    settled = False
    if admin_tokens and order_no:
        ah = {"Authorization": "Bearer "+admin_tokens[0][1], "Content-Type": "application/json", "X-Tenant-Id": "1"}
        sr = requests.post(f"{BASE}/api/admin/sportsbook/resettle", headers=ah, json={"orderNo": order_no}, timeout=30)
        out["settle_api"] = {"status": sr.status_code, "body": sr.json() if sr.headers.get("content-type","").startswith("application/json") else sr.text[:200]}
        settled = sr.status_code == 200 and sr.json().get("code") == 0
    time.sleep(2)
    cur.execute("SELECT order_no, status, settle_result FROM bet_order WHERE order_no=%s", (order_no,))
    out["order_after"] = cur.fetchone()
    cur.execute("SELECT state, release_reason FROM exposure_reservation WHERE biz_order_no=%s", (order_no,))
    out["res_after"] = cur.fetchone()
    cur.execute("SELECT odds_id, current_exposure, reserved_exposure FROM market_exposure WHERE odds_id=%s", (o["oddsId"],))
    out["market_after"] = cur.fetchone()
conn.close()
rds = redis.Redis(host="127.0.0.1", port=6530, db=0, decode_responses=True)
key = f"market:exposure:1:{o['oddsId']}"
out["redis_after"] = rds.hgetall(key)
print(json.dumps(out, ensure_ascii=False, indent=2, default=str))
