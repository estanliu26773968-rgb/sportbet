#!/usr/bin/env python3
"""P2-P4 risk system acceptance runner."""
from __future__ import annotations

import argparse
import json
import sys
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

import requests

CASES = ROOT / "data" / "cases"


def login(base: str, account: str, password: str = "Abc12345") -> requests.Session:
    s = requests.Session()
    s.headers.update({"Content-Type": "application/json", "X-Tenant-Id": "1"})
    r = s.post(f"{base}/api/auth/login", json={"account": account, "password": password}, timeout=15)
    data = r.json()
    assert data.get("code") == 0, data
    s.headers["Authorization"] = f"Bearer {data['data']['accessToken']}"
    return s


def run_limit_cases(base: str) -> dict:
    cases = json.loads((CASES / "risk_limit_cases.json").read_text(encoding="utf-8"))
    s = login(base, "jmuser11")
    odds = s.get(f"{base}/api/sportsbook/odds/50001", timeout=15).json()["data"][0]
    results = []
    for c in cases:
        if c.get("legs"):
            continue
        body = {
            "betType": "PRE_MATCH",
            "totalStake": c["stake"],
            "idempotentKey": f"risk-limit-{uuid.uuid4().hex[:8]}",
            "selections": [{
                "oddsId": odds["oddsId"],
                "oddsValue": odds["odds"],
                "oddsVersion": odds["version"],
            }],
        }
        r = s.post(f"{base}/api/sportsbook/bet", json=body, timeout=30).json()
        ok = r.get("code") == c.get("expectCode", 0)
        results.append({"case": c["name"], "pass": ok, "response": r})
    return {"section": "limit", "results": results}


def run_exposure_admin(base: str, admin_token: str) -> dict:
    s = requests.Session()
    s.headers.update({"Authorization": f"Bearer {admin_token}", "X-Tenant-Id": "1"})
    markets = s.get(f"{base}/api/admin/risk/exposure/markets", timeout=15).json()
    reservations = s.get(f"{base}/api/admin/risk/exposure/reservations", timeout=15).json()
    return {
        "section": "exposure_admin",
        "markets_code": markets.get("code"),
        "reservations_code": reservations.get("code"),
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base", default="http://localhost:8080")
    args = parser.parse_args()
    report = {"sections": []}
    report["sections"].append(run_limit_cases(args.base))
    out = ROOT / "stress" / "risk_p2_p4_acceptance_result.json"
    out.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    failed = sum(1 for sec in report["sections"] for r in sec.get("results", []) if not r.get("pass", True))
    print(json.dumps({"failed": failed, "output": str(out)}, ensure_ascii=False))
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
