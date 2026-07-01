import json
import sys
import time
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

import requests
import yaml
from playwright.sync_api import sync_playwright

from utils.sign_util import payment_callback_sign

cfg = yaml.safe_load((ROOT / "data/config.yaml").read_text(encoding="utf-8"))
base = cfg["api"]["base_url"].rstrip("/")
web = "http://localhost:5173"
username = f"dbg_{uuid.uuid4().hex[:6]}"
password = "Abc12345"

s = requests.Session()
s.headers["Content-Type"] = "application/json"
s.post(f"{base}/api/auth/register", json={
    "username": username, "password": password,
    "phone": f"139{uuid.uuid4().int % 10 ** 8:08d}",
})
login = s.post(f"{base}/api/auth/login", json={"account": username, "password": password}).json()
token = login["data"]["accessToken"]
s.headers["Authorization"] = f"Bearer {token}"

recharge = s.post(f"{base}/api/payment/recharge", json={
    "channelCode": "ALIPAY", "amount": 5000, "idempotentKey": f"K_{uuid.uuid4().hex[:8]}",
}).json()
order = recharge["data"]["orderNo"]
body, _ = payment_callback_sign(
    cfg["secrets"]["payment_api_key"],
    merchant_no=cfg["secrets"]["merchant_no"],
    order_no=order,
    third_order_no=f"T_{int(time.time() * 1000)}",
    amount=5000,
)
s.post(f"{base}/third/payment/callback", json=body)

with sync_playwright() as p:
    page = p.chromium.launch(headless=True).new_page()
    page.goto(f"{web}/login")
    page.fill('input[placeholder*="用户名"]', username)
    page.fill('input[type="password"]', password)
    page.get_by_role("button", name="登录").click()
    page.wait_for_timeout(2000)
    page.goto(f"{web}/sports")
    page.wait_for_timeout(4000)
    info = page.evaluate("""() => ({
      url: location.href,
      oddBtns: document.querySelectorAll('.odd-btn').length,
      submitDisabled: document.querySelector('.submit-btn')?.disabled,
      metrics: window.__SPORTBET_STRESS__?.getStressMetrics?.(),
      text: document.body.innerText.slice(0, 800)
    })""")
    print(json.dumps(info, indent=2, ensure_ascii=True))
    if info["oddBtns"]:
        page.locator(".odd-btn").first.click()
        page.wait_for_timeout(800)
        info2 = page.evaluate("""() => ({
          submitDisabled: document.querySelector('.submit-btn')?.disabled,
          hasSlip: Boolean(document.querySelector('.bet-slip'))
        })""")
        print("after click:", json.dumps(info2, indent=2))
        page.locator(".submit-btn").click()
        page.wait_for_timeout(4000)
        msgs = page.locator(".el-message").all_text_contents()
        print("messages:", [m.encode('ascii', 'replace').decode() for m in msgs])
