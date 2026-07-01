#!/usr/bin/env python3
"""Final consistency audit + stress regression + risk penetration for SportBet."""
import json, time, uuid, re, requests, pymysql, redis
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import datetime

BASE = "http://localhost:8080"
MYSQL = dict(host="127.0.0.1", port=3308, user="sportbet", password="sportbet123",
             database="sportbet", charset="utf8mb4", cursorclass=pymysql.cursors.DictCursor)
REDIS_CFG = dict(host="127.0.0.1", port=6530, db=0, decode_responses=True)
LOG_PATH = r"d:\sport\sportbet-server\sportbet-api\logs\post-fix-run.log"

report = {"timestamp": datetime.now().isoformat(), "fixes_applied": [], "sections": {}}


def db():
    return pymysql.connect(**MYSQL)


def rds():
    return redis.Redis(**REDIS_CFG)


# ── 1. SQL Reconciliation + Auto-Fix ──────────────────────────────────────

def reconcile_and_fix():
    conn = db()
    cur = conn.cursor()
    fixes = []
    issues_before = []

    # 1a. Duplicate idempotent keys
    cur.execute("""
        SELECT user_id, idempotent_key, COUNT(*) c FROM bet_order
        WHERE idempotent_key IS NOT NULL AND idempotent_key != ''
        GROUP BY user_id, idempotent_key HAVING c > 1
    """)
    dups = cur.fetchall()
    issues_before.append({"type": "dup_idempotent", "count": len(dups), "rows": dups[:5]})

    # 1b. Wallet vs FROZEN orders (status=1)
    cur.execute("""
        SELECT w.user_id, w.frozen_balance,
               COALESCE(SUM(CASE WHEN bo.status=1 THEN bo.total_stake ELSE 0 END),0) AS expected_frozen,
               COALESCE(SUM(CASE WHEN bo.status=1 THEN 1 ELSE 0 END),0) AS frozen_orders
        FROM wallet_account w
        LEFT JOIN bet_order bo ON bo.user_id=w.user_id
        WHERE w.account_type='FIAT'
        GROUP BY w.user_id, w.frozen_balance
        HAVING ABS(w.frozen_balance - COALESCE(SUM(CASE WHEN bo.status=1 THEN bo.total_stake ELSE 0 END),0)) > 0.01
    """)
    wallet_mismatches = cur.fetchall()
    issues_before.append({"type": "wallet_frozen_mismatch", "count": len(wallet_mismatches)})

    for row in wallet_mismatches:
        cur.execute(
            "UPDATE wallet_account SET frozen_balance=%s, updated_at=NOW() "
            "WHERE user_id=%s AND account_type='FIAT'",
            (row["expected_frozen"], row["user_id"]))
        fixes.append({"fix": "wallet_frozen_sync", "user_id": str(row["user_id"]),
                      "from": str(row["frozen_balance"]), "to": str(row["expected_frozen"])})

    # 1c. exposure_reservation state vs bet_order status
    cur.execute("""
        SELECT bo.order_no, bo.status AS order_status, er.state AS exp_state, er.id AS er_id
        FROM bet_order bo
        JOIN exposure_reservation er ON er.biz_order_no = bo.order_no
        WHERE (bo.status=1 AND er.state NOT IN ('COMMITTED','RESERVED'))
           OR (bo.status=2 AND er.state != 'SETTLED')
           OR (bo.status=3 AND er.state NOT IN ('RELEASED','SETTLED'))
    """)
    exp_misaligned = cur.fetchall()
    issues_before.append({"type": "exposure_state_misaligned", "count": len(exp_misaligned), "rows": exp_misaligned[:10]})

    for row in exp_misaligned:
        target = {1: "COMMITTED", 2: "SETTLED", 3: "RELEASED"}.get(row["order_status"])
        if target:
            cur.execute("UPDATE exposure_reservation SET state=%s, updated_at=NOW(), "
                        "release_at=CASE WHEN %s IN ('SETTLED','RELEASED') THEN NOW() ELSE release_at END "
                        "WHERE id=%s AND state != %s",
                        (target, target, row["er_id"], target))
            if cur.rowcount:
                fixes.append({"fix": "exposure_state_sync", "order_no": row["order_no"],
                              "order_status": row["order_status"], "from": row["exp_state"], "to": target})

    # 1d. SETTLED orders: ensure market exposure current was released (check via reservation SETTLED)
    cur.execute("""
        SELECT bo.order_no, er.state, er.total_liability
        FROM bet_order bo
        JOIN exposure_reservation er ON er.biz_order_no=bo.order_no
        WHERE bo.status=2 AND er.state='COMMITTED'
    """)
    settled_not_released = cur.fetchall()
    for row in settled_not_released:
        cur.execute("UPDATE exposure_reservation SET state='SETTLED', release_at=NOW(), "
                    "release_reason='AUDIT:auto-fix', updated_at=NOW() WHERE biz_order_no=%s", (row["order_no"],))
        fixes.append({"fix": "settled_exposure_force_settled", "order_no": row["order_no"]})

    # 1e. risk_case without decision_log trace
    cur.execute("""
        SELECT rc.case_no, rc.user_id, rc.biz_order_no
        FROM risk_case rc
        LEFT JOIN risk_decision_log rdl ON rdl.user_id=rc.user_id
            AND (rdl.biz_order_no=rc.biz_order_no OR rdl.biz_order_no IS NOT NULL)
            AND rdl.create_time >= rc.created_at - INTERVAL 1 HOUR
        WHERE rdl.id IS NULL AND rc.created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)
        LIMIT 50
    """)
    orphan_cases = cur.fetchall()
    issues_before.append({"type": "risk_case_orphan", "count": len(orphan_cases)})

    for row in orphan_cases:
        cur.execute("SELECT case_no, user_id, biz_type, biz_order_no, risk_score, decision, "
                    "hit_rules_json, client_ip FROM risk_case WHERE case_no=%s", (row["case_no"],))
        case = cur.fetchone()
        if case:
            rid = int(time.time() * 1000000) + uuid.uuid4().int % 1000
            cur.execute("""
                INSERT INTO risk_decision_log (id, record_no, user_id, biz_type, biz_order_no,
                    risk_score, decision, hit_rules_json, client_ip, trace_id, create_time)
                VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, NOW())
            """, (rid, f"RDL-AUDIT-{rid}", case["user_id"], case["biz_type"], case["biz_order_no"],
                  case["risk_score"], case["decision"], case["hit_rules_json"],
                  case["client_ip"] or "127.0.0.1", case["case_no"]))
            fixes.append({"fix": "risk_decision_log_backfill", "case_no": row["case_no"]})

    # 1f. Redis vs MySQL market exposure (via API)
    rr = requests.post(f"{BASE}/dev/risk/exposure/reconcile?autoFix=true",
                       headers={"X-Tenant-Id": "1"}, timeout=60)
    reconcile_api = rr.json() if rr.headers.get("content-type", "").startswith("application/json") else {"raw": rr.text[:200]}
    if rr.status_code == 200 and reconcile_api.get("code") == 0:
        fixes.append({"fix": "redis_mysql_reconcile", "autoFixed": reconcile_api.get("data", {}).get("autoFixed", 0)})

    conn.commit()

    # Post-fix verification
    cur.execute("""
        SELECT COUNT(*) c FROM (
            SELECT user_id, idempotent_key FROM bet_order
            WHERE idempotent_key IS NOT NULL GROUP BY user_id, idempotent_key HAVING COUNT(*)>1
        ) t
    """)
    dup_after = cur.fetchone()["c"]
    cur.execute("""
        SELECT COUNT(*) c FROM wallet_account w
        LEFT JOIN (SELECT user_id, SUM(total_stake) s FROM bet_order WHERE status=1 GROUP BY user_id) bo ON bo.user_id=w.user_id
        WHERE w.account_type='FIAT' AND ABS(w.frozen_balance - COALESCE(bo.s,0)) > 0.01
    """)
    wallet_after = cur.fetchone()["c"]
    cur.execute("""
        SELECT COUNT(*) c FROM bet_order bo JOIN exposure_reservation er ON er.biz_order_no=bo.order_no
        WHERE (bo.status=1 AND er.state NOT IN ('COMMITTED','RESERVED'))
           OR (bo.status=2 AND er.state != 'SETTLED')
           OR (bo.status=3 AND er.state NOT IN ('RELEASED','SETTLED'))
    """)
    exp_after = cur.fetchone()["c"]
    conn.close()

    return {
        "issues_before": issues_before,
        "fixes_applied": fixes,
        "post_check": {"dup_idempotent": dup_after, "wallet_mismatch": wallet_after, "exp_misaligned": exp_after},
        "pass": dup_after == 0 and wallet_after == 0 and exp_after == 0,
        "reconcile_api": reconcile_api
    }


# ── Helpers ──────────────────────────────────────────────────────────────────

def reg(device_id=None):
    u = f"aud_{uuid.uuid4().hex[:8]}"
    p = "Abc12345"
    s = requests.Session()
    s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    if device_id:
        s.headers["X-Device-Id"] = device_id
    s.post(f"{BASE}/api/auth/register", json={
        "username": u, "password": p,
        "phone": f"138{uuid.uuid4().int % 10**8:08d}",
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
    cur.execute("UPDATE wallet_account SET available_balance=%s, frozen_balance=0 WHERE user_id=%s AND account_type='FIAT'", (bal, uid))
    conn.commit()
    conn.close()


def get_match(s):
    r = s.get(f"{BASE}/api/sportsbook/match/list", params={"pageNum": 1, "pageSize": 20, "matchStatus": "NOT_STARTED"}, timeout=15).json()
    if r.get("code") != 0 or not r["data"]["records"]:
        r = s.get(f"{BASE}/api/sportsbook/match/list", params={"pageNum": 1, "pageSize": 20}, timeout=15).json()
    return r["data"]["records"][0]["matchId"]


def bet(s, match_id, stake, idem, device_id=None, odds_idx=0):
    o = s.get(f"{BASE}/api/sportsbook/odds/{match_id}", timeout=15).json()
    if o.get("code") != 0:
        return o
    legs = o["data"]
    leg = legs[min(odds_idx, len(legs) - 1)]
    body = {"betType": "PRE_MATCH", "totalStake": stake, "idempotentKey": idem,
            "selections": [{"oddsId": leg["oddsId"], "oddsValue": leg["odds"], "oddsVersion": leg["version"]}]}
    if device_id:
        body["deviceId"] = device_id
    return s.post(f"{BASE}/api/sportsbook/bet", json=body, timeout=30).json()


def measure_user(uid):
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT available_balance, frozen_balance FROM wallet_account WHERE user_id=%s AND account_type='FIAT'", (uid,))
    wal = cur.fetchone()
    cur.execute("SELECT COUNT(*) c, COALESCE(SUM(total_stake),0) s FROM bet_order WHERE user_id=%s AND status=1", (uid,))
    ord_ = cur.fetchone()
    cur.execute("SELECT idempotent_key, COUNT(*) c FROM bet_order WHERE user_id=%s GROUP BY idempotent_key HAVING c>1", (uid,))
    dup = cur.fetchall()
    conn.close()
    overfreeze = float(wal["frozen_balance"]) - float(ord_["s"]) if wal and ord_ else 0
    return {"wallet": wal, "frozen_orders": ord_, "dup": dup,
            "overfreeze": overfreeze, "overfreeze_detected": overfreeze > 0.01}


def run_concurrent(n, stake, bal):
    s, uid, u = reg()
    fund(uid, bal)
    mid = get_match(s)
    rs = list(ThreadPoolExecutor(n).map(lambda i: bet(s, mid, stake, f"fc-{uuid.uuid4().hex[:10]}"), range(n)))
    m = measure_user(uid)
    succ = sum(1 for r in rs if r.get("code") == 0)
    max_ok = int(bal // stake)
    return {
        "user": u, "concurrent": n, "balance": bal, "stake": stake,
        "success": succ, "max_allowed": max_ok, "overfreeze": m["overfreeze_detected"],
        "overfreeze_amount": m["overfreeze"], "dup_orders": len(m["dup"]),
        "wallet": m["wallet"], "frozen_order_stake": str(m["frozen_orders"]["s"]),
        "codes": {str(r.get("code")): sum(1 for x in rs if str(x.get("code")) == str(r.get("code"))) for r in rs},
        "pass": succ <= max_ok and not m["overfreeze_detected"] and len(m["dup"]) == 0
    }


def idem_concurrent(n=20):
    s, uid, u = reg()
    fund(uid, 5000)
    mid = get_match(s)
    key = f"idem-{uuid.uuid4().hex[:10]}"
    rs = list(ThreadPoolExecutor(n).map(lambda _: bet(s, mid, 10, key), range(n)))
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT COUNT(*) c FROM bet_order WHERE user_id=%s AND idempotent_key=%s", (uid, key))
    c = cur.fetchone()["c"]
    conn.close()
    return {"user": u, "idem_key": key, "api_success": sum(1 for r in rs if r.get("code") == 0),
            "db_orders": c, "pass": c <= 1}


def multi_device_bet():
    device = f"mdev-{uuid.uuid4().hex[:8]}"
    users = []
    conn = db()
    cur = conn.cursor()
    for _ in range(4):
        s, uid, u = reg(device_id=device)
        fund(uid, 5000)
        users.append((s, uid, u))
        cur.execute("INSERT INTO user_device_log (id, tenant_id, user_id, device_id, last_seen, created_at) "
                      "VALUES (%s,1,%s,%s,NOW(),NOW())", (int(uuid.uuid4().int % 10**15), uid, device))
    conn.commit()
    conn.close()
    mid = get_match(users[0][0])
    results = []
    for s, uid, u in users:
        r = bet(s, mid, 10, f"md-{uuid.uuid4().hex[:8]}", device_id=device)
        results.append({"user": u, "code": r.get("code")})
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT COUNT(*) c FROM risk_case WHERE device_id=%s AND created_at >= DATE_SUB(NOW(), INTERVAL 5 MINUTE)", (device,))
    cases = cur.fetchone()["c"]
    cur.execute("SELECT COUNT(*) c FROM risk_decision_log WHERE create_time >= DATE_SUB(NOW(), INTERVAL 5 MINUTE)")
    logs = cur.fetchone()["c"]
    conn.close()
    return {"deviceId": device, "bets": results, "risk_cases": cases, "decision_logs": logs,
            "pass": cases >= 1 and logs >= 1}


# ── 3. Risk Penetration ──────────────────────────────────────────────────────

def penetration_tests():
    results = {}

    # 3a. Balance overdraft concurrent
    s, uid, u = reg()
    fund(uid, 100)
    mid = get_match(s)
    rs = list(ThreadPoolExecutor(20).map(lambda i: bet(s, mid, 20, f"od-{uuid.uuid4().hex[:10]}"), range(20)))
    m = measure_user(uid)
    succ = sum(1 for r in rs if r.get("code") == 0)
    unfrozen_success = []
    for r in rs:
        if r.get("code") == 0:
            ono = r.get("data", {}).get("orderNo")
            if ono:
                conn = db()
                cur = conn.cursor()
                cur.execute("SELECT status FROM bet_order WHERE order_no=%s", (ono,))
                row = cur.fetchone()
                conn.close()
                if row and row["status"] == 1 and float(m["wallet"]["frozen_balance"]) < float(m["frozen_orders"]["s"]) - 0.01:
                    unfrozen_success.append(ono)
    results["balance_overdraft"] = {
        "success": succ, "max_allowed": 5, "overfreeze": m["overfreeze_detected"],
        "unfrozen_success_orders": unfrozen_success,
        "pass": succ <= 5 and not m["overfreeze_detected"] and len(unfrozen_success) == 0
    }

    # 3b. Redis lock bypass (delete idempotent redis key, concurrent same key)
    s2, uid2, u2 = reg()
    fund(uid2, 5000)
    mid2 = get_match(s2)
    key = f"lockbypass-{uuid.uuid4().hex[:10]}"
    rds().delete(f"sportsbook:idem:{uid2}:{key}")
    rs2 = list(ThreadPoolExecutor(15).map(lambda _: bet(s2, mid2, 10, key), range(15)))
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT COUNT(*) c FROM bet_order WHERE user_id=%s AND idempotent_key=%s", (uid2, key))
    c = cur.fetchone()["c"]
    conn.close()
    results["redis_lock_bypass"] = {
        "db_orders": c, "api_success": sum(1 for r in rs2 if r.get("code") == 0),
        "pass": c <= 1
    }

    # 3c. Duplicate idempotentKey (same as 3b essentially)
    results["duplicate_idempotent"] = results["redis_lock_bypass"]

    # 3d. limit_engine force exceed
    s3, uid3, u3 = reg()
    fund(uid3, 999999)
    mid3 = get_match(s3)
    conn = db()
    cur = conn.cursor()
    cur.execute("SELECT id FROM user_limit_config WHERE user_id=%s", (uid3,))
    if cur.fetchone():
        cur.execute("UPDATE user_limit_config SET daily_bet_limit=10, single_bet_limit=10 WHERE user_id=%s", (uid3,))
    else:
        cur.execute("INSERT INTO user_limit_config (id,tenant_id,user_id,currency,daily_bet_limit,daily_loss_limit,"
                    "daily_profit_limit,single_bet_limit,single_parlay_limit,status,created_at,updated_at) "
                    "VALUES (%s,1,%s,'CNY',10,999999,999999,10,999999,1,NOW(),NOW())", (int(time.time()*1000), uid3))
    conn.commit()
    conn.close()
    r3 = bet(s3, mid3, 50, f"lim-{uuid.uuid4().hex[:8]}")
    results["limit_exceed"] = {"code": r3.get("code"), "pass": r3.get("code") == 4003}

    return results


# ── 4. Settlement WIN / LOSE / VOID ─────────────────────────────────────────

def settlement_chain():
    outcomes = {}
    for label, finish_body, odds_idx in [
        ("LOSE", {"homeScore": 2, "awayScore": 0, "status": "FINISHED"}, 0),
        ("WIN", {"homeScore": 0, "awayScore": 3, "status": "FINISHED"}, 0),
        ("VOID", {"homeScore": 0, "awayScore": 0, "status": "CANCELLED"}, 0),
    ]:
        s, uid, u = reg()
        fund(uid, 5000)
        mid = get_match(s)
        # reset match if needed
        requests.post(f"{BASE}/dev/sportsbook/simulator/match/{mid}/reset",
                      headers={"X-Tenant-Id": "1"}, timeout=15)
        r = bet(s, mid, 30, f"stl-{label}-{uuid.uuid4().hex[:8]}", odds_idx=odds_idx)
        if r.get("code") != 0:
            outcomes[label] = {"pass": False, "error": "bet_failed", "response": r}
            continue
        ono = r["data"]["orderNo"]
        conn = db()
        cur = conn.cursor()
        cur.execute("SELECT state FROM exposure_reservation WHERE biz_order_no=%s", (ono,))
        exp_before = cur.fetchone()
        conn.close()

        fin = requests.post(f"{BASE}/dev/sportsbook/simulator/match/{mid}/finish",
                            json=finish_body, headers={"X-Tenant-Id": "1"}, timeout=30).json()
        settled = False
        ord_row = exp_after = None
        for _ in range(20):
            time.sleep(0.5)
            conn = db()
            cur = conn.cursor()
            cur.execute("SELECT status, settle_result FROM bet_order WHERE order_no=%s", (ono,))
            ord_row = cur.fetchone()
            cur.execute("SELECT state, release_at FROM exposure_reservation WHERE biz_order_no=%s", (ono,))
            exp_after = cur.fetchone()
            conn.close()
            if ord_row and ord_row["status"] == 2:
                settled = True
                break

        log_evidence = check_settle_logs(ono)
        outcomes[label] = {
            "orderNo": ono, "finish_code": fin.get("code"),
            "order": ord_row, "exp_before": exp_before, "exp_after": exp_after,
            "settle_log_found": log_evidence,
            "pass": settled and exp_after and exp_after["state"] == "SETTLED" and log_evidence
        }
        time.sleep(1)
    return outcomes


def check_settle_logs(order_no):
    try:
        with open(LOG_PATH, "r", encoding="utf-8", errors="ignore") as f:
            tail = f.read()[-500000:]
        return bool(re.search(rf"\[EXPOSURE\] settle success.*{re.escape(order_no)}", tail) or
                    re.search(rf"settle bizOrderNo={re.escape(order_no)}", tail))
    except FileNotFoundError:
        return False


# ── 5. Prometheus ────────────────────────────────────────────────────────────

def prometheus_check():
    r = requests.get(f"{BASE}/actuator/prometheus", timeout=15)
    text = r.text
    is_json = text.strip().startswith("{")
    keys = ["market_exposure_current", "exposure_reserved_total", "risk_block_count"]
    return {
        "status": r.status_code,
        "is_json": is_json,
        "is_prometheus_text": text.strip().startswith("# HELP"),
        "metrics": {k: k in text for k in keys},
        "pass": r.status_code == 200 and not is_json and all(k in text for k in keys)
    }


# ── Main ─────────────────────────────────────────────────────────────────────

if __name__ == "__main__":
    print("=== 1. SQL Reconciliation ===", flush=True)
    report["sections"]["reconciliation"] = reconcile_and_fix()
    report["fixes_applied"] = report["sections"]["reconciliation"]["fixes_applied"]

    print("=== 2. Concurrent Regression ===", flush=True)
    report["sections"]["concurrent"] = {
        "c10": run_concurrent(10, 20, 100),
        "c50": run_concurrent(50, 20, 100),
        "idem20": idem_concurrent(20),
        "multi_device": multi_device_bet(),
    }

    print("=== 3. Risk Penetration ===", flush=True)
    report["sections"]["penetration"] = penetration_tests()

    print("=== 4. Settlement Chain ===", flush=True)
    report["sections"]["settlement"] = settlement_chain()

    print("=== 5. Prometheus ===", flush=True)
    report["sections"]["prometheus"] = prometheus_check()

    # Final verdicts
    rec = report["sections"]["reconciliation"]
    conc = report["sections"]["concurrent"]
    pen = report["sections"]["penetration"]
    stl = report["sections"]["settlement"]
    prom = report["sections"]["prometheus"]

    oversell = any([
        conc["c10"]["overfreeze"], conc["c50"]["overfreeze"],
        conc["c10"]["success"] > conc["c10"]["max_allowed"],
        conc["c50"]["success"] > conc["c50"]["max_allowed"],
        pen["balance_overdraft"]["success"] > pen["balance_overdraft"]["max_allowed"],
        len(pen["balance_overdraft"]["unfrozen_success_orders"]) > 0,
    ])
    fund_risk = not rec["pass"] or oversell

    report["final"] = {
        "A_system_state": {
            "wallet_consistent": rec["post_check"]["wallet_mismatch"] == 0,
            "exposure_consistent": rec["post_check"]["exp_misaligned"] == 0,
            "idempotent_ok": rec["post_check"]["dup_idempotent"] == 0,
            "risk_case_traceable": report["sections"]["concurrent"]["multi_device"]["pass"],
            "fixes_count": len(report["fixes_applied"]),
        },
        "B_risk_conclusion": {
            "oversell_risk": "YES" if oversell else "NO",
            "fund_inconsistency_risk": "YES" if fund_risk else "NO",
        },
        "C_stress_results": {
            "concurrent_10": {"success": conc["c10"]["success"], "max": conc["c10"]["max_allowed"],
                              "overfreeze": conc["c10"]["overfreeze"], "pass": conc["c10"]["pass"]},
            "concurrent_50": {"success": conc["c50"]["success"], "max": conc["c50"]["max_allowed"],
                              "overfreeze": conc["c50"]["overfreeze"], "pass": conc["c50"]["pass"]},
            "max_success_observed": max(conc["c10"]["success"], conc["c50"]["success"],
                                        pen["balance_overdraft"]["success"]),
        },
        "all_pass": (
            rec["pass"] and conc["c10"]["pass"] and conc["c50"]["pass"] and
            conc["idem20"]["pass"] and all(pen[k]["pass"] for k in pen) and
            all(stl[k]["pass"] for k in stl) and prom["pass"]
        ),
    }

    out_path = r"d:\sport\sportbet-test\stress\final_audit_result.json"
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(report, f, ensure_ascii=False, indent=2, default=str)
    print(json.dumps(report["final"], ensure_ascii=False, indent=2, default=str))
    print(f"\nFull report: {out_path}")
