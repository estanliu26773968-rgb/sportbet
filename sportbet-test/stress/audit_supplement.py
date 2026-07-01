#!/usr/bin/env python3
"""Supplemental audit scenarios - outputs to stdout JSON"""
import json, time, uuid, requests, pymysql, redis
from concurrent.futures import ThreadPoolExecutor, as_completed

BASE = "http://localhost:8080"

def db():
    return pymysql.connect(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
                           database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)

def reg(prefix):
    u = f"{prefix}_{uuid.uuid4().hex[:8]}"; p = "Abc12345"
    s = requests.Session(); s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    s.post(f"{BASE}/api/auth/register", json={"username": u, "password": p, "phone": f"138{uuid.uuid4().int%10**8:08d}"}, timeout=15)
    r = s.post(f"{BASE}/api/auth/login", json={"account": u, "password": p}, timeout=15).json()
    s.headers["Authorization"] = f"Bearer {r['data']['accessToken']}"
    conn = db(); cur = conn.cursor(); cur.execute("SELECT id FROM users WHERE username=%s", (u,)); uid = cur.fetchone()["id"]; conn.close()
    return s, uid, u

def fund(uid, bal):
    conn = db(); cur = conn.cursor()
    cur.execute("UPDATE wallet_account SET available_balance=%s, frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'", (bal, uid))
    conn.commit(); conn.close()

def odds(s):
    return s.get(f"{BASE}/api/sportsbook/odds/50001", timeout=15).json()["data"][0]

def bet(s, o, stake, idem, device=None):
    body = {"betType": "PRE_MATCH", "totalStake": stake, "idempotentKey": idem,
            "selections": [{"oddsId": o["oddsId"], "oddsValue": o["odds"], "oddsVersion": o["version"]}]}
    if device: body["deviceId"] = device
    return requests.Session().post(f"{BASE}/api/sportsbook/bet", headers=s.headers, json=body, timeout=30).json()

out = {}

# S1
s1, uid1, _ = reg("auds1"); fund(uid1, 100); o = odds(s1)
rs = list(ThreadPoolExecutor(50).map(lambda i: bet(s1, o, 20, f"s1-{uuid.uuid4().hex[:8]}"), range(50)))
succ = [r for r in rs if r.get("code") == 0]
conn = db(); cur = conn.cursor()
cur.execute("SELECT available_balance, frozen_balance FROM wallet_account WHERE user_id=%s AND account_type='FIAT'", (uid1,))
wal = cur.fetchone()
cur.execute("SELECT COUNT(*) c FROM bet_order WHERE user_id=%s AND created_at>DATE_SUB(NOW(),INTERVAL 2 MINUTE)", (uid1,))
ord = cur.fetchone()["c"]
conn.close()
out["s1"] = {"api_success": len(succ), "accepted_stake": len(succ)*20, "wallet": wal, "orders": ord,
             "pass": len(succ)*20 <= 100 and float(wal["frozen_balance"]) <= 100,
             "sample": succ[0] if succ else rs[0]}

# S2
s2, uid2, _ = reg("auds2"); fund(uid2, 5000); o = odds(s2); idem = f"fix-{uuid.uuid4().hex[:8]}"
rs2 = list(ThreadPoolExecutor(20).map(lambda _: bet(s2, o, 10, idem), range(20)))
conn = db(); cur = conn.cursor()
cur.execute("SELECT COUNT(*) c FROM exposure_reservation WHERE idempotent_key=%s", (idem,)); res = cur.fetchone()["c"]
cur.execute("SELECT COUNT(*) c FROM bet_order WHERE user_id=%s AND created_at>DATE_SUB(NOW(),INTERVAL 2 MINUTE)", (uid2,)); ord2 = cur.fetchone()["c"]
conn.close()
out["s2"] = {"reservations": res, "orders": ord2, "codes": list({r.get("code") for r in rs2}),
             "pass": res <= 1 and ord2 <= 1}

# S4 scheduler - force RESERVED backdated
conn = db(); cur = conn.cursor()
cur.execute("SELECT id, reservation_no FROM exposure_reservation ORDER BY id DESC LIMIT 1")
row = cur.fetchone()
if row:
    cur.execute("UPDATE exposure_reservation SET state='RESERVED', release_at=NULL, release_reason=NULL, created_at=DATE_SUB(NOW(), INTERVAL 6 MINUTE) WHERE id=%s", (row["id"],))
    conn.commit()
    before = dict(row)
    cur.execute("SELECT state, release_reason FROM exposure_reservation WHERE id=%s", (row["id"],))
    st_before = cur.fetchone()
conn.close()
print("S4 waiting 70s for scheduler...", flush=True)
time.sleep(70)
conn = db(); cur = conn.cursor()
cur.execute("SELECT state, release_reason FROM exposure_reservation WHERE id=%s", (row["id"],))
st_after = cur.fetchone(); conn.close()
out["s4"] = {"reservation_id": row["id"], "before": st_before, "after": st_after,
             "pass": st_after["state"] == "RELEASED" and "TTL" in (st_after.get("release_reason") or "")}

# S7 device - 4 accounts same device
dev = f"dev-audit-{uuid.uuid4().hex[:6]}"
cases = []
for i in range(4):
    s, uid, u = reg(f"dev{i}"); fund(uid, 500); o = odds(s)
    r = bet(s, o, 10, f"d7-{uuid.uuid4().hex[:8]}", device=dev)
    cases.append({"user": u, "code": r.get("code")})
conn = db(); cur = conn.cursor()
cur.execute("SELECT COUNT(*) c FROM risk_case"); rc = cur.fetchone()["c"]
cur.execute("SELECT case_no, status, hit_rules_json FROM risk_case ORDER BY id DESC LIMIT 3"); latest = cur.fetchall()
cur.execute("SELECT COUNT(DISTINCT user_id) c FROM user_device_log WHERE device_id=%s", (dev,)); devcnt = cur.fetchone()["c"]
conn.close()
out["s7"] = {"device_id": dev, "device_user_count": devcnt, "risk_case_count": rc, "latest_cases": latest,
             "bet_results": cases, "pass": rc > 0 or devcnt >= 3}

# S8 arbitrage - call admin evaluate API with user token (may 401) - use direct DB+login bet opposite
s8a, uid8, _ = reg("arb1"); fund(uid8, 5000); o = odds(s8a)
# find opposite odds on same match
conn = db(); cur = conn.cursor()
cur.execute("SELECT id, selection, odds FROM odds_info WHERE match_id=50001 AND status=1 LIMIT 3")
legs = cur.fetchall(); conn.close()
if len(legs) >= 2:
    body1 = {"betType":"PRE_MATCH","totalStake":50,"idempotentKey":"arb-a-"+uuid.uuid4().hex[:6],
             "selections":[{"oddsId":str(legs[0]["id"]),"oddsValue":float(legs[0]["odds"]),"oddsVersion":1}]}
    r1 = requests.Session().post(f"{BASE}/api/sportsbook/bet", headers=s8a.headers, json=body1, timeout=30).json()
    body2 = {"betType":"PRE_MATCH","totalStake":50,"idempotentKey":"arb-b-"+uuid.uuid4().hex[:6],
             "selections":[{"oddsId":str(legs[1]["id"]),"oddsValue":float(legs[1]["odds"]),"oddsVersion":1}]}
    r2 = requests.Session().post(f"{BASE}/api/sportsbook/bet", headers=s8a.headers, json=body2, timeout=30).json()
    conn = db(); cur = conn.cursor()
    cur.execute("SELECT decision, hit_rules_json FROM risk_decision_log WHERE user_id=%s ORDER BY create_time DESC LIMIT 2", (uid8,))
    logs = cur.fetchall(); conn.close()
    out["s8"] = {"bet1": r1, "bet2": r2, "risk_logs": logs,
                 "pass": any("ARBITRAGE" in (l.get("hit_rules_json") or "") for l in logs)}
else:
    out["s8"] = {"pass": False, "error": "insufficient odds legs"}

# P1 fresh bet evidence
s0, uid0, _ = reg("p1ev"); fund(uid0, 500); o = odds(s0)
r0 = bet(s0, o, 10, "p1-"+uuid.uuid4().hex[:8])
conn = db(); cur = conn.cursor()
cur.execute("SELECT reservation_no, state FROM exposure_reservation WHERE user_id=%s ORDER BY id DESC LIMIT 1", (uid0,))
exp = cur.fetchone(); conn.close()
rds = redis.Redis(host="127.0.0.1", port=6530, db=0, decode_responses=True)
keys = sorted(rds.keys("market:exposure:*"))[:2]
out["p1"] = {"bet_response_code": r0.get("code"), "reservation": exp, "redis_sample": {k: rds.hgetall(k) for k in keys}}

print(json.dumps(out, ensure_ascii=False, indent=2, default=str))
