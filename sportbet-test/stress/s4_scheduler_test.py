#!/usr/bin/env python3
"""S4 scheduler test - insert orphan RESERVED row"""
import json, time, pymysql, redis

conn = pymysql.connect(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
                       database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)
cur = conn.cursor()
rid = int(time.time() * 1000)
res_no = f"EXP{rid}"
biz = f"BO-AUDIT-S4-{rid}"
leg = '[{"oddsId":50003,"liability":10.0}]'
cur.execute("""
INSERT INTO exposure_reservation
(id, reservation_no, tenant_id, user_id, biz_type, biz_order_no, idempotent_key,
 total_liability, currency, state, leg_details_json, expire_at, version, created_at)
VALUES (%s,%s,1,999999,'SPORT_BET',%s,%s,10,'CNY','RESERVED',%s,DATE_SUB(NOW(),INTERVAL 1 MINUTE),0,DATE_SUB(NOW(),INTERVAL 6 MINUTE))
""", (rid, res_no, biz, f"idem-s4-{rid}", leg))
conn.commit()
cur.execute("SELECT id, state, created_at, release_reason FROM exposure_reservation WHERE reservation_no=%s", (res_no,))
before = cur.fetchone()
conn.close()
print("BEFORE", json.dumps(before, default=str))
print("waiting 65s...", flush=True)
time.sleep(65)
conn = pymysql.connect(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
                       database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)
cur = conn.cursor()
cur.execute("SELECT id, state, release_reason, release_at FROM exposure_reservation WHERE reservation_no=%s", (res_no,))
after = cur.fetchone()
conn.close()
print("AFTER", json.dumps(after, default=str))
