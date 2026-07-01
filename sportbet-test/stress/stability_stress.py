"""
Stability stress harness: WS flood + page switching + continuous betting.

Usage:
  pip install playwright requests pyyaml websocket-client
  playwright install chromium
  python stress/stability_stress.py --duration 1800 --push-rate 10

Env (backend high-frequency push, restart required):
  SPORTBET_WEBSOCKET_SIMULATOR_DELAY_MS=100
  SPORTBET_WEBSOCKET_SIMULATOR_ODDS_PROBABILITY=100
"""

from __future__ import annotations

import argparse
import json
import statistics
import sys
import time
import uuid
from dataclasses import dataclass, field
from datetime import datetime
from pathlib import Path

import requests
import yaml

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

try:
    from playwright.sync_api import sync_playwright, Page, WebSocket
except ImportError as exc:
    print("Missing playwright. Run: pip install playwright && playwright install chromium")
    raise SystemExit(1) from exc


@dataclass
class Sample:
    ts: float
    heap_mb: float | None
    odds_map: int
    match_map: int
    ws_ref: int
    ws_listeners: int
    ws_ready: int
    ws_connections: int
    route: str
    long_task_ms: float | None = None


@dataclass
class StressReport:
    duration_s: float
    samples: list[Sample] = field(default_factory=list)
    ws_open_events: int = 0
    ws_close_events: int = 0
    max_concurrent_ws: int = 0
    bet_attempts: int = 0
    bet_success: int = 0
    bet_failures: list[str] = field(default_factory=list)
    navigation_count: int = 0
    frame_drops: list[float] = field(default_factory=list)

    def summary(self) -> dict:
        heaps = [s.heap_mb for s in self.samples if s.heap_mb is not None]
        odds_sizes = [s.odds_map for s in self.samples]
        ws_counts = [s.ws_connections for s in self.samples]
        long_tasks = [s.long_task_ms for s in self.samples if s.long_task_ms is not None]

        heap_growth = (heaps[-1] - heaps[0]) if len(heaps) >= 2 else 0
        odds_growth = (odds_sizes[-1] - odds_sizes[0]) if len(odds_sizes) >= 2 else 0

        return {
            "duration_s": round(self.duration_s, 1),
            "samples": len(self.samples),
            "memory": {
                "heap_start_mb": round(heaps[0], 2) if heaps else None,
                "heap_end_mb": round(heaps[-1], 2) if heaps else None,
                "heap_growth_mb": round(heap_growth, 2),
                "heap_max_mb": round(max(heaps), 2) if heaps else None,
                "pass": heap_growth < 50,
            },
            "store": {
                "odds_map_start": odds_sizes[0] if odds_sizes else 0,
                "odds_map_end": odds_sizes[-1] if odds_sizes else 0,
                "odds_map_growth": odds_growth,
                "pass": odds_growth <= 5,
            },
            "websocket": {
                "open_events": self.ws_open_events,
                "close_events": self.ws_close_events,
                "max_concurrent": self.max_concurrent_ws,
                "pass": self.max_concurrent_ws <= 1,
            },
            "ui": {
                "long_task_p95_ms": round(statistics.quantiles(long_tasks, n=20)[18], 2) if len(long_tasks) >= 20 else (
                    round(max(long_tasks), 2) if long_tasks else 0
                ),
                "long_task_max_ms": round(max(long_tasks), 2) if long_tasks else 0,
                "pass": (max(long_tasks) if long_tasks else 0) < 200,
            },
            "betting": {
                "attempts": self.bet_attempts,
                "success": self.bet_success,
                "success_rate": round(self.bet_success / self.bet_attempts, 4) if self.bet_attempts else 1,
                "failures": self.bet_failures[:10],
                "pass": self.bet_attempts == 0 or self.bet_success == self.bet_attempts,
            },
            "navigation_count": self.navigation_count,
        }


def load_config() -> dict:
    with (ROOT / "data" / "config.yaml").open(encoding="utf-8") as f:
        return yaml.safe_load(f)


def prepare_stress_data(config: dict) -> None:
    from db.db_client import DBClient

    seed_path = ROOT / "db" / "seeds" / "seed-sports.sql"
    if not seed_path.exists():
        return
    sql = seed_path.read_text(encoding="utf-8")
    statements = [s.strip() for s in sql.split(";") if s.strip() and not s.strip().startswith("--")]
    db = DBClient(config["db"])
    with db.connection() as conn:
        with conn.cursor() as cur:
            for stmt in statements:
                if stmt.upper().startswith("USE "):
                    continue
                cur.execute(stmt)


def api_session(base_url: str) -> tuple[requests.Session, dict]:
    username = f"stress_{uuid.uuid4().hex[:8]}"
    password = "Abc12345"
    phone = f"139{uuid.uuid4().int % 10_000_000_000:010d}"[-11:]
    s = requests.Session()
    s.headers.update({"Content-Type": "application/json"})

    reg = s.post(f"{base_url}/api/auth/register", json={
        "username": username, "password": password, "phone": phone,
    }, timeout=15).json()
    if reg.get("code") != 0:
        raise RuntimeError(f"register failed: {reg}")

    login = s.post(f"{base_url}/api/auth/login", json={
        "account": username, "password": password,
    }, timeout=15).json()
    if login.get("code") != 0:
        raise RuntimeError(f"login failed: {login}")

    token = login["data"]["accessToken"]
    s.headers["Authorization"] = f"Bearer {token}"
    return s, {"username": username, "password": password, "token": token}


def ensure_balance(
    session: requests.Session,
    base_url: str,
    secrets: dict,
    amount: float = 5000,
) -> None:
    from utils.sign_util import payment_callback_sign

    recharge = session.post(f"{base_url}/api/payment/recharge", json={
        "channelCode": "ALIPAY",
        "amount": amount,
        "idempotentKey": f"STRESS_{uuid.uuid4().hex[:12]}",
    }, timeout=15).json()
    if recharge.get("code") != 0:
        raise RuntimeError(f"recharge failed: {recharge}")
    order_no = recharge["data"]["orderNo"]
    third = f"STRESS_{int(time.time() * 1000)}"
    body, _ = payment_callback_sign(
        secrets["payment_api_key"],
        merchant_no=secrets["merchant_no"],
        order_no=order_no,
        third_order_no=third,
        amount=amount,
    )
    cb = session.post(f"{base_url}/third/payment/callback", json=body, timeout=15).json()
    if cb.get("code") not in (0, "SUCCESS", 200):
        raise RuntimeError(f"payment callback failed: {cb}")


def read_metrics(page: Page) -> dict:
    return page.evaluate("""() => {
      const stress = window.__SPORTBET_STRESS__
      const mem = performance.memory ? performance.memory.usedJSHeapSize / 1048576 : null
      const base = stress ? stress.getStressMetrics() : { ws: {}, store: {} }
      return {
        heap_mb: mem,
        odds_map: base.store?.oddsMapSize ?? 0,
        match_map: base.store?.matchMapSize ?? 0,
        ws_ref: base.ws?.refCount ?? 0,
        ws_listeners: base.ws?.statusListenerCount ?? 0,
        ws_ready: base.ws?.wsReadyState ?? 3,
      }
    }""")


def try_bet_on_page(page: Page) -> bool:
    if "/sports" not in page.url:
        return False
    try:
        upcoming = page.locator(".sports-match-item").filter(has_text="未开始")
        if upcoming.count() > 0:
            upcoming.first.click()
            page.wait_for_timeout(600)
        page.wait_for_selector(".odd-btn", timeout=8000)
        page.locator(".odd-btn").first.click()
        page.wait_for_timeout(400)
        submit = page.locator(".submit-btn")
        submit.wait_for(state="visible", timeout=5000)
        if submit.is_disabled():
            return False
        submit.click()
        page.wait_for_selector(".el-message--success", timeout=8000)
        return True
    except Exception:
        return False


def run_stress(
    *,
    base_url: str,
    web_url: str,
    secrets: dict,
    duration_s: int,
    sample_interval_s: float,
    nav_interval_s: float,
    bet_interval_s: float,
) -> StressReport:
    session, creds = api_session(base_url)
    ensure_balance(session, base_url, secrets)

    report = StressReport(duration_s=duration_s)
    active_ws: list[WebSocket] = []

    with sync_playwright() as p:
        browser = p.chromium.launch(headless=True)
        context = browser.new_context()
        page = context.new_page()

        def on_ws(ws: WebSocket) -> None:
            if "/ws/odds" in ws.url:
                active_ws.append(ws)
                report.ws_open_events += 1
                report.max_concurrent_ws = max(report.max_concurrent_ws, len(active_ws))

                def on_close() -> None:
                    if ws in active_ws:
                        active_ws.remove(ws)
                    report.ws_close_events += 1

                ws.on("close", on_close)

        page.on("websocket", on_ws)
        page.add_init_script("""
          window.__longTasks = [];
          try {
            const obs = new PerformanceObserver((list) => {
              for (const e of list.getEntries()) window.__longTasks.push(e.duration);
            });
            obs.observe({ entryTypes: ['longtask'] });
          } catch (_) {}
        """)

        page.goto(f"{web_url}/login", wait_until="networkidle", timeout=60000)
        page.fill('input[placeholder*="用户名"]', creds["username"])
        page.fill('input[type="password"]', creds["password"])
        page.get_by_role("button", name="登录").click()
        page.wait_for_url(lambda url: "/login" not in url, timeout=30000)
        page.goto(f"{web_url}/wallet", wait_until="domcontentloaded", timeout=30000)
        page.wait_for_timeout(1500)

        start = time.time()
        last_nav = 0.0
        last_bet = 0.0
        last_sample = 0.0
        routes = ["/sports", "/wallet", "/orders", "/sports"]

        while time.time() - start < duration_s:
            now = time.time() - start

            if "/sports" in page.url:
                page.evaluate("() => window.__SPORTBET_STRESS__?.injectOddsBurst?.(10)")

            if now - last_sample >= sample_interval_s:
                metrics = read_metrics(page)
                long_task = page.evaluate("""() => {
                  const tasks = window.__longTasks || [];
                  window.__longTasks = [];
                  return tasks.length ? Math.max(...tasks) : null;
                }""")
                report.samples.append(Sample(
                    ts=now,
                    heap_mb=metrics.get("heap_mb"),
                    odds_map=metrics.get("odds_map", 0),
                    match_map=metrics.get("match_map", 0),
                    ws_ref=metrics.get("ws_ref", 0),
                    ws_listeners=metrics.get("ws_listeners", 0),
                    ws_ready=metrics.get("ws_ready", 3),
                    ws_connections=len([w for w in active_ws if w]),
                    route=page.url,
                    long_task_ms=long_task,
                ))
                report.max_concurrent_ws = max(report.max_concurrent_ws, len(active_ws))
                last_sample = now

            bet_due = now - last_bet >= bet_interval_s

            if bet_due:
                if "/sports" not in page.url:
                    page.goto(f"{web_url}/sports", wait_until="domcontentloaded", timeout=30000)
                    page.wait_for_timeout(1200)
                report.bet_attempts += 1
                try:
                    ok = try_bet_on_page(page)
                    if ok:
                        report.bet_success += 1
                    else:
                        report.bet_failures.append(f"t={now:.0f}s ui bet not confirmed")
                except Exception as exc:
                    report.bet_failures.append(f"t={now:.0f}s {exc}")
                last_bet = now
                last_nav = now

            elif now - last_nav >= nav_interval_s:
                route = routes[report.navigation_count % len(routes)]
                page.goto(f"{web_url}{route}", wait_until="domcontentloaded", timeout=30000)
                report.navigation_count += 1
                last_nav = now
                if route == "/sports":
                    page.wait_for_timeout(800)

            page.wait_for_timeout(100)

        browser.close()

    report.duration_s = time.time() - start
    return report


def main() -> None:
    parser = argparse.ArgumentParser(description="SportBet stability stress test")
    parser.add_argument("--duration", type=int, default=300, help="seconds (1800 = 30min)")
    parser.add_argument("--sample-interval", type=float, default=10.0)
    parser.add_argument("--nav-interval", type=float, default=3.0)
    parser.add_argument("--bet-interval", type=float, default=15.0)
    parser.add_argument("--push-rate", type=int, default=10, help="expected WS msg/s (info only)")
    parser.add_argument("--output", type=str, default="")
    args = parser.parse_args()

    cfg = load_config()
    base_url = cfg["api"]["base_url"].rstrip("/")
    web_url = cfg.get("web", {}).get("base_url", "http://localhost:5173").rstrip("/")

    prepare_stress_data(cfg)

    print(f"[stress] start {datetime.now().isoformat()}")
    print(f"[stress] duration={args.duration}s web={web_url} api={base_url}")
    print(f"[stress] target push-rate ~{args.push_rate} msg/s (set backend SPORTBET_WEBSOCKET_SIMULATOR_DELAY_MS=100)")

    report = run_stress(
        base_url=base_url,
        web_url=web_url,
        secrets=cfg["secrets"],
        duration_s=args.duration,
        sample_interval_s=args.sample_interval,
        nav_interval_s=args.nav_interval,
        bet_interval_s=args.bet_interval,
    )

    summary = report.summary()
    summary["expected_push_rate"] = args.push_rate
    summary["overall_pass"] = all(
        summary[k]["pass"] for k in ("memory", "store", "websocket", "ui", "betting") if k in summary
    )

    out = json.dumps(summary, indent=2, ensure_ascii=False)
    print(out)

    if args.output:
        Path(args.output).write_text(out, encoding="utf-8")

    raise SystemExit(0 if summary["overall_pass"] else 1)


if __name__ == "__main__":
    main()
