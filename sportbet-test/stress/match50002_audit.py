#!/usr/bin/env python3
import json, uuid, time, requests, pymysql
BASE = "http://localhost:8080"

def db():
    return pymysql.connect(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
                           database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)

def reg(p):
    u = f"{p}_{uuid.uuid4().hex[:6]}"; pw = "Abc12345"
    s = requests.Session(); s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    s.post(f"{BASE}/api/auth/register", json={"username": u, "password": pw, "phone": f"136{uuid.uuid4().int%10**8:08d}"}, timeout=15)
    r = s.post(f"{BASE}/api/auth/login", json={"account": u, "password": pw}, timeout=15).json()
    s.headers["Authorization"] = "Bearer " + r["data"]["accessToken"]
    conn = db(); cur = conn.cursor(); cur.execute("SELECT id FROM users WHERE username=%s", (u,)); uid = cur.fetchone()["id"]; conn.close()
    return s, uid

def fund(uid, bal):
    conn = db(); cur = conn.cursor()
    cur.execute("UPDATE wallet_account SET available_balance=%s, frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'", (bal, uid))
    conn.commit(); conn.close()

out = {}
# S3
s, uid = reg("l3"); fund(uid, 50000)
conn = db(); cur = conn.cursor()
cur.execute("INSERT INTO market_limit_config (id,tenant_id,odds_id,market_max_exposure,market_max_payout,status) VALUES (%s,1,51001,1000,5000,1) ON DUPLICATE KEY UPDATE market_max_exposure=1000,status=1", (int(uuid.uuid4().int%10**15),))
conn.commit(); conn.close()
out["s3"] = s.post(f"{BASE}/api/sportsbook/bet", json={"betType": "PRE_MATCH", "totalStake": 100, "idempotentKey": "s3b-"+uuid.uuid4().hex[:8],
    "selections": [{"oddsId": "51001", "oddsValue": 1.75, "oddsVersion": 1}]}, timeout=30).json()
conn = db(); cur = conn.cursor(); cur.execute("DELETE FROM market_limit_config WHERE odds_id=51001"); conn.commit(); conn.close()

# S8
s8, uid8 = reg("a8"); fund(uid8, 50000)
b1 = s8.post(f"{BASE}/api/sportsbook/bet", json={"betType": "PRE_MATCH", "totalStake": 50, "idempotentKey": "a8-1-"+uuid.uuid4().hex[:6],
    "selections": [{"oddsId": "51001", "oddsValue": 1.75, "oddsVersion": 1}]}, timeout=30).json()
time.sleep(1)
b2 = s8.post(f"{BASE}/api/sportsbook/bet", json={"betType": "PRE_MATCH", "totalStake": 50, "idempotentKey": "a8-2-"+uuid.uuid4().hex[:6],
    "selections": [{"oddsId": "51002", "oddsValue": 2.1, "oddsVersion": 1}]}, timeout=30).json()
conn = db(); cur = conn.cursor()
cur.execute("SELECT decision, hit_rules_json FROM risk_decision_log WHERE user_id=%s ORDER BY create_time DESC LIMIT 5", (uid8,))
out["s8"] = {"b1": b1, "b2": b2, "logs": cur.fetchall()}; conn.close()

# S5 WIN
s5, uid5 = reg("w5"); fund(uid5, 5000)
conn = db(); cur = conn.cursor(); cur.execute("UPDATE match_info SET match_status=1, home_score=0, away_score=0 WHERE id=50002"); conn.commit(); conn.close()
rb = s5.post(f"{BASE}/api/sportsbook/bet", json={"betType": "PRE_MATCH", "totalStake": 30, "idempotentKey": "w5-"+uuid.uuid4().hex[:8],
    "selections": [{"oddsId": "51001", "oddsValue": 1.75, "oddsVersion": 1}]}, timeout=30).json()
time.sleep(2)
on = (rb.get("data") or {}).get("orderNo")
if on:
    conn = db(); cur = conn.cursor()
    cur.execute("SELECT current_exposure, reserved_exposure FROM market_exposure WHERE odds_id=51001"); eb = cur.fetchone()
    cur.execute("UPDATE match_info SET match_status=2, home_score=2, away_score=0 WHERE id=50002")
    cur.execute("UPDATE bet_detail SET result='WIN' WHERE order_no=%s", (on,)); conn.commit(); conn.close()
    tok = requests.post(f"{BASE}/api/auth/login", json={"account": "jmuser11", "password": "Abc12345"}, timeout=10).json()["data"]["accessToken"]
    sr = requests.post(f"{BASE}/api/admin/sportsbook/resettle", headers={"Authorization": "Bearer "+tok, "Content-Type": "application/json", "X-Tenant-Id": "1"}, json={"orderNo": on}, timeout=30).json()
    time.sleep(2)
    conn = db(); cur = conn.cursor()
    cur.execute("SELECT current_exposure, reserved_exposure FROM market_exposure WHERE odds_id=51001"); ea = cur.fetchone()
    cur.execute("SELECT state, release_reason FROM exposure_reservation WHERE biz_order_no=%s", (on,)); ra = cur.fetchone()
    cur.execute("SELECT status, settle_result FROM bet_order WHERE order_no=%s", (on,)); bo = cur.fetchone()
    conn.close()
    out["s5"] = {"bet": rb, "settle": sr, "exp_before": eb, "exp_after": ea, "res": ra, "order": bo}
else:
    out["s5"] = {"bet": rb}

# S6 VOID
s6, uid6 = reg("v6"); fund(uid6, 5000)
conn = db(); cur = conn.cursor(); cur.execute("UPDATE match_info SET match_status=1 WHERE id=50002"); conn.commit(); conn.close()
rb6 = s6.post(f"{BASE}/api/sportsbook/bet", json={"betType": "PRE_MATCH", "totalStake": 25, "idempotentKey": "v6-"+uuid.uuid4().hex[:8],
    "selections": [{"oddsId": "51002", "oddsValue": 2.1, "oddsVersion": 1}]}, timeout=30).json()
time.sleep(2)
on6 = (rb6.get("data") or {}).get("orderNo")
if on6:
    conn = db(); cur = conn.cursor()
    cur.execute("SELECT current_exposure FROM market_exposure WHERE odds_id=51002"); eb6 = cur.fetchone()
    cur.execute("UPDATE match_info SET match_status=3 WHERE id=50002")
    cur.execute("UPDATE bet_detail SET result='VOID' WHERE order_no=%s", (on6,)); conn.commit(); conn.close()
    tok = requests.post(f"{BASE}/api/auth/login", json={"account": "jmuser11", "password": "Abc12345"}, timeout=10).json()["data"]["accessToken"]
    sr6 = requests.post(f"{BASE}/api/admin/sportsbook/resettle", headers={"Authorization": "Bearer "+tok, "Content-Type": "application/json", "X-Tenant-Id": "1"}, json={"orderNo": on6}, timeout=30).json()
    time.sleep(2)
    conn = db(); cur = conn.cursor()
    cur.execute("SELECT current_exposure FROM market_exposure WHERE odds_id=51002"); ea6 = cur.fetchone()
    cur.execute("SELECT state, release_reason FROM exposure_reservation WHERE biz_order_no=%s", (on6,)); ra6 = cur.fetchone()
    conn.close()
    out["s6"] = {"bet": rb6, "settle": sr6, "exp_before": eb6, "exp_after": ea6, "res": ra6}
else:
    out["s6"] = {"bet": rb6}

print(json.dumps(out, ensure_ascii=False, indent=2, default=str))
