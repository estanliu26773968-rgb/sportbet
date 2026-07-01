#!/usr/bin/env python3
"""Final audit scenarios S3,S5,S6,S8 + admin rbac bootstrap for settle only"""
import json, uuid, time, requests, pymysql, redis

BASE = "http://localhost:8080"

def db():
    return pymysql.connect(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
                           database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)

def login_user(account="jmuser11", pwd="Abc12345"):
    s = requests.Session(); s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    r = s.post(f"{BASE}/api/auth/login", json={"account": account, "password": pwd}, timeout=15).json()
    s.headers["Authorization"] = f"Bearer {r['data']['accessToken']}"
    return s, r

def reg(prefix):
    u = f"{prefix}_{uuid.uuid4().hex[:6]}"; p = "Abc12345"
    s = requests.Session(); s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    s.post(f"{BASE}/api/auth/register", json={"username": u, "password": p, "phone": f"137{uuid.uuid4().int%10**8:08d}"}, timeout=15)
    r = s.post(f"{BASE}/api/auth/login", json={"account": u, "password": p}, timeout=15).json()
    s.headers["Authorization"] = f"Bearer {r['data']['accessToken']}"
    conn = db(); cur = conn.cursor(); cur.execute("SELECT id FROM users WHERE username=%s", (u,)); uid = cur.fetchone()["id"]; conn.close()
    return s, uid, u

out = {}

# grant jmuser11 SUPER_ADMIN for admin API audit (test setup)
conn = db(); cur = conn.cursor()
cur.execute("SELECT id FROM users WHERE username='jmuser11'")
row = cur.fetchone()
if row:
    uid_admin = row["id"]
    cur.execute("INSERT IGNORE INTO sys_user_role (id,user_id,role_id,is_primary) VALUES (%s,%s,180001,1)",
                (int(time.time()*1000), uid_admin))
    conn.commit()
    out["rbac_granted"] = uid_admin
conn.close()

s_admin, lr = login_user()
out["admin_token_user"] = "jmuser11"

# S3 market limit
s3, uid3, _ = reg("lim3"); conn = db(); cur = conn.cursor()
cur.execute("UPDATE wallet_account SET available_balance=50000,frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'", (uid3,))
cur.execute("INSERT INTO market_limit_config (id,tenant_id,odds_id,market_max_exposure,market_max_payout,status) VALUES (%s,1,51011,1000,5000,1) ON DUPLICATE KEY UPDATE market_max_exposure=1000,status=1", (int(uuid.uuid4().int%10**15),))
conn.commit()
o = s3.get(f"{BASE}/api/sportsbook/odds/50001", timeout=15).json()["data"]
leg = next(x for x in o if x["oddsId"] == "51011" or x["oddsId"] == 51011)
r3 = s3.post(f"{BASE}/api/sportsbook/bet", json={"betType":"PRE_MATCH","totalStake":100,"idempotentKey":"s3-"+uuid.uuid4().hex[:8],
    "selections":[{"oddsId":leg["oddsId"],"oddsValue":leg["odds"],"oddsVersion":leg["version"]}]}, timeout=30).json()
out["s3"] = r3
cur.execute("DELETE FROM market_limit_config WHERE odds_id=51011"); conn.commit(); conn.close()

# S8 arbitrage - same user two opposite legs match 50001
s8, uid8, _ = reg("arb8"); conn = db(); cur = conn.cursor()
cur.execute("UPDATE wallet_account SET available_balance=50000,frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'", (uid8,))
conn.commit(); conn.close()
b1 = s8.post(f"{BASE}/api/sportsbook/bet", json={"betType":"PRE_MATCH","totalStake":50,"idempotentKey":"arb1-"+uuid.uuid4().hex[:6],
    "selections":[{"oddsId":"51011","oddsValue":2.3,"oddsVersion":1}]}, timeout=30).json()
time.sleep(1)
b2 = s8.post(f"{BASE}/api/sportsbook/bet", json={"betType":"PRE_MATCH","totalStake":50,"idempotentKey":"arb2-"+uuid.uuid4().hex[:6],
    "selections":[{"oddsId":"51012","oddsValue":3.1,"oddsVersion":1}]}, timeout=30).json()
conn = db(); cur = conn.cursor()
cur.execute("SELECT decision, hit_rules_json FROM risk_decision_log WHERE user_id=%s ORDER BY create_time DESC LIMIT 5", (uid8,))
logs = cur.fetchall(); conn.close()
out["s8"] = {"bet1": b1, "bet2": b2, "risk_logs": logs}

# S5 WIN settlement
s5, uid5, _ = reg("win5"); conn = db(); cur = conn.cursor()
cur.execute("UPDATE wallet_account SET available_balance=5000,frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'", (uid5,))
cur.execute("UPDATE match_info SET match_status=1, home_score=0, away_score=0 WHERE id=50001"); conn.commit(); conn.close()
leg5 = s5.get(f"{BASE}/api/sportsbook/odds/50001", timeout=15).json()["data"][0]
r5bet = s5.post(f"{BASE}/api/sportsbook/bet", json={"betType":"PRE_MATCH","totalStake":30,"idempotentKey":"win5-"+uuid.uuid4().hex[:8],
    "selections":[{"oddsId":leg5["oddsId"],"oddsValue":leg5["odds"],"oddsVersion":leg5["version"]}]}, timeout=30).json()
time.sleep(2)
order_no = (r5bet.get("data") or {}).get("orderNo")
conn = db(); cur = conn.cursor()
if order_no:
    cur.execute("SELECT current_exposure FROM market_exposure WHERE odds_id=%s", (leg5["oddsId"],)); exp_before = cur.fetchone()
    cur.execute("UPDATE match_info SET match_status=2, home_score=2, away_score=0 WHERE id=50001")
    cur.execute("UPDATE bet_detail SET result='WIN' WHERE order_no=%s", (order_no,)); conn.commit()
    ah = {"Authorization": s_admin.headers["Authorization"], "Content-Type": "application/json", "X-Tenant-Id": "1"}
    sr = requests.post(f"{BASE}/api/admin/sportsbook/resettle", headers=ah, json={"orderNo": order_no}, timeout=30).json()
    time.sleep(2)
    cur.execute("SELECT state, release_reason FROM exposure_reservation WHERE biz_order_no=%s", (order_no,)); res_after = cur.fetchone()
    cur.execute("SELECT current_exposure FROM market_exposure WHERE odds_id=%s", (leg5["oddsId"],)); exp_after = cur.fetchone()
    out["s5"] = {"bet": r5bet, "settle_api": sr, "exp_before": exp_before, "exp_after": exp_after, "res_after": res_after}
conn.close()

# S6 VOID - use cancelled match
s6, uid6, _ = reg("void6"); conn = db(); cur = conn.cursor()
cur.execute("UPDATE wallet_account SET available_balance=5000,frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'", (uid6,))
cur.execute("UPDATE match_info SET match_status=1 WHERE id=50002"); conn.commit(); conn.close()
o6 = s6.get(f"{BASE}/api/sportsbook/odds/50002", timeout=15).json()["data"][0]
r6bet = s6.post(f"{BASE}/api/sportsbook/bet", json={"betType":"PRE_MATCH","totalStake":25,"idempotentKey":"void6-"+uuid.uuid4().hex[:8],
    "selections":[{"oddsId":o6["oddsId"],"oddsValue":o6["odds"],"oddsVersion":o6["version"]}]}, timeout=30).json()
time.sleep(2)
order6 = (r6bet.get("data") or {}).get("orderNo")
conn = db(); cur = conn.cursor()
if order6:
    cur.execute("SELECT current_exposure, odds_id FROM market_exposure me JOIN exposure_reservation er ON JSON_EXTRACT(er.leg_details_json,'$[0].oddsId')=me.odds_id WHERE er.biz_order_no=%s LIMIT 1", (order6,))
    try:
        exp6b = cur.fetchone()
    except:
        cur.execute("SELECT current_exposure FROM market_exposure WHERE odds_id=%s", (o6["oddsId"],)); exp6b = cur.fetchone()
    cur.execute("UPDATE match_info SET match_status=3 WHERE id=50002")
    cur.execute("UPDATE bet_detail SET result='VOID' WHERE order_no=%s", (order6,)); conn.commit()
    ah = {"Authorization": s_admin.headers["Authorization"], "Content-Type": "application/json", "X-Tenant-Id": "1"}
    sr6 = requests.post(f"{BASE}/api/admin/sportsbook/resettle", headers=ah, json={"orderNo": order6}, timeout=30).json()
    time.sleep(2)
    cur.execute("SELECT state, release_reason FROM exposure_reservation WHERE biz_order_no=%s", (order6,)); res6 = cur.fetchone()
    cur.execute("SELECT current_exposure FROM market_exposure WHERE odds_id=%s", (o6["oddsId"],)); exp6a = cur.fetchone()
    out["s6"] = {"bet": r6bet, "settle_api": sr6, "exp_before": exp6b, "exp_after": exp6a, "res_after": res6}
conn.close()

# P4 admin API
ah = {"Authorization": s_admin.headers["Authorization"], "X-Tenant-Id": "1"}
out["p4_admin_rules"] = requests.get(f"{BASE}/api/admin/risk/rules", headers=ah, timeout=15).json()
out["p4_admin_exposure"] = requests.get(f"{BASE}/api/admin/risk/exposure/market", headers=ah, timeout=15).json()

# P4 prometheus - try management
for path in ["/actuator/prometheus", "/actuator/metrics"]:
    pr = requests.get(BASE+path, headers=ah, timeout=10)
    out[f"prom_{path}"] = {"status": pr.status_code, "body_head": pr.text[:400]}

print(json.dumps(out, ensure_ascii=False, indent=2, default=str))
