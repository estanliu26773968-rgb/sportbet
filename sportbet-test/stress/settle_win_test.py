#!/usr/bin/env python3
import json, time, requests, pymysql
BASE = "http://localhost:8080"
ORDER = "BO1781873196292"
ODDS = 50003
MATCH = 50001

conn = pymysql.connect(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
                       database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)
cur = conn.cursor()
cur.execute("SELECT current_exposure, reserved_exposure FROM market_exposure WHERE odds_id=%s", (ODDS,))
exp_before = cur.fetchone()
cur.execute("SELECT state, release_reason, total_liability FROM exposure_reservation WHERE biz_order_no=%s", (ORDER,))
res_before = cur.fetchone()
cur.execute("UPDATE match_info SET match_status=2, home_score=2, away_score=0 WHERE id=%s", (MATCH,))
cur.execute("UPDATE bet_detail SET result='WIN' WHERE order_no=%s", (ORDER,))
conn.commit(); conn.close()

tok = requests.post(f"{BASE}/api/auth/login", json={"account": "jmuser11", "password": "Abc12345"}, timeout=10).json()["data"]["accessToken"]
sr = requests.post(f"{BASE}/api/admin/sportsbook/resettle", headers={"Authorization": "Bearer "+tok, "Content-Type": "application/json", "X-Tenant-Id": "1"},
                   json={"orderNo": ORDER}, timeout=30).json()
time.sleep(2)
conn = pymysql.connect(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
                       database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)
cur = conn.cursor()
cur.execute("SELECT current_exposure, reserved_exposure FROM market_exposure WHERE odds_id=%s", (ODDS,))
exp_after = cur.fetchone()
cur.execute("SELECT state, release_reason FROM exposure_reservation WHERE biz_order_no=%s", (ORDER,))
res_after = cur.fetchone()
cur.execute("SELECT status, settle_result FROM bet_order WHERE order_no=%s", (ORDER,))
order_after = cur.fetchone()
conn.close()
print(json.dumps({"settle_api": sr, "exp_before": exp_before, "exp_after": exp_after,
                  "res_before": res_before, "res_after": res_after, "order_after": order_after}, default=str, indent=2))
