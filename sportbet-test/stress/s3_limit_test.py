#!/usr/bin/env python3
import json, uuid, requests, pymysql
BASE = "http://localhost:8080"

def db():
    return pymysql.connect(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
                           database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)

def reg():
    u = f"t_{uuid.uuid4().hex[:6]}"; pw = "Abc12345"
    s = requests.Session(); s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    s.post(f"{BASE}/api/auth/register", json={"username": u, "password": pw, "phone": f"135{uuid.uuid4().int%10**8:08d}"}, timeout=15)
    r = s.post(f"{BASE}/api/auth/login", json={"account": u, "password": pw}, timeout=15).json()
    s.headers["Authorization"] = "Bearer " + r["data"]["accessToken"]
    conn = db(); cur = conn.cursor(); cur.execute("SELECT id FROM users WHERE username=%s", (u,)); uid = cur.fetchone()["id"]; conn.close()
    conn = db(); cur = conn.cursor()
    cur.execute("UPDATE wallet_account SET available_balance=50000, frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'", (uid,))
    conn.commit(); conn.close()
    return s

s = reg()
o = s.get(f"{BASE}/api/sportsbook/odds/50001", timeout=15).json()["data"][0]
conn = db(); cur = conn.cursor()
cur.execute("INSERT INTO market_limit_config (id,tenant_id,odds_id,market_max_exposure,market_max_payout,status) VALUES (%s,1,%s,1000,5000,1) ON DUPLICATE KEY UPDATE market_max_exposure=1000,status=1",
            (int(uuid.uuid4().int%10**15), int(o["oddsId"])))
conn.commit()
r = s.post(f"{BASE}/api/sportsbook/bet", json={"betType":"PRE_MATCH","totalStake":100,"idempotentKey":"s3x-"+uuid.uuid4().hex[:8],
    "selections":[{"oddsId":o["oddsId"],"oddsValue":o["odds"],"oddsVersion":o["version"]}]}, timeout=30).json()
cur.execute("DELETE FROM market_limit_config WHERE odds_id=%s", (int(o["oddsId"]),)); conn.commit(); conn.close()
print(json.dumps({"oddsId": o["oddsId"], "s3_response": r}, ensure_ascii=False))
