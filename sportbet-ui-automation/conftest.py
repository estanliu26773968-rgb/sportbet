"""
Pytest 全局 Fixture 配置

作用：
    - 配置 Playwright 浏览器上下文（视口、录屏、Trace、中文环境）
    - 提供 page、api、db、各 Page Object
    - 失败时自动截图与日志归档
    - 已登录态 authenticated_page fixture

设计思路：
    将 TypeScript fixtures/test.fixture.ts 的能力迁移到 pytest + conftest；
    测试用例只关注业务步骤，环境由 fixture 注入。

维护人：
    SportBet Automation
"""

import json
from pathlib import Path

import allure
import pytest
from playwright.sync_api import BrowserContext, Page

from pages.home_page import HomePage
from pages.login_page import LoginPage
from pages.lottery_page import LotteryPage
from pages.mock_pay_page import MockPayPage
from pages.orders_page import OrdersPage
from pages.profile_page import ProfilePage
from pages.sport_page import SportPage
from pages.wallet_page import WalletPage
from utils.api_util import ApiUtil
from utils.config import config, ROOT_DIR
from utils.db_util import DbUtil
from utils.logger import logger
from utils.screenshot_util import capture_screenshot, save_failure_logs


# ---------------------------------------------------------------------------
# Playwright 浏览器上下文默认参数（pytest-playwright 会读取此 hook）
# ---------------------------------------------------------------------------
@pytest.fixture(scope="session")
def browser_type_launch_args(pytestconfig: pytest.Config) -> dict:
    """
    浏览器启动参数

    说明：
        headless 优先级：pytest --headed > .env HEADLESS
        slow_mo 优先级：pytest --slowmo > .env SLOW_MO
    """
    headless = config.headless
    if pytestconfig.getoption("--headed"):
        headless = False

    slow_mo = config.slow_mo
    slowmo_option = pytestconfig.getoption("--slowmo")
    if slowmo_option:
        slow_mo = int(slowmo_option)

    return {"headless": headless, "slow_mo": slow_mo}


@pytest.fixture(scope="session")
def browser_context_args() -> dict:
    """
    浏览器上下文参数

    包含：
        - base_url：所有 page.goto('/path') 自动拼接
        - 录屏、locale、时区
    """
    ctx: dict = {
        "base_url": config.base_url,
        "locale": "zh-CN",
        "timezone_id": "Asia/Shanghai",
        "viewport": {"width": 1440, "height": 900},
    }
    if config.video_on_failure:
        # 仅保留失败视频，节省磁盘
        video_dir = ROOT_DIR / "videos"
        video_dir.mkdir(exist_ok=True)
        ctx["record_video_dir"] = str(video_dir)
        ctx["record_video_size"] = {"width": 1440, "height": 900}
    return ctx


@pytest.fixture(scope="session")
def browser_context_options(browser_context_args: dict) -> dict:
    """合并 headless 等选项。"""
    return {
        **browser_context_args,
    }


# ---------------------------------------------------------------------------
# 基础依赖 Fixture
# ---------------------------------------------------------------------------
@pytest.fixture(scope="session")
def api_client() -> ApiUtil:
    """API 客户端（session 级，可跨用例复用 token）。"""
    return ApiUtil()


@pytest.fixture
def db() -> DbUtil:
    """数据库连接（用例级，结束自动 close）。"""
    client = DbUtil()
    yield client
    client.close()


@pytest.fixture
def user_id(db: DbUtil) -> int:
    """
    测试账号对应的 user_id

    校验目的：
        确认 jmuser11 等账号已在库中注册，否则后续 DB 断言无意义
    """
    uid = db.get_user_id_by_account(config.test_account)
    assert uid is not None, f"测试账号 {config.test_account} 在 users 表中不存在"
    return uid


# ---------------------------------------------------------------------------
# Page 增强：收集 console / network，失败归档
# ---------------------------------------------------------------------------
@pytest.fixture
def page(context: BrowserContext, request: pytest.FixtureRequest) -> Page:
    """
    自定义 page fixture

    在 pytest-playwright 默认 page 基础上增加：
        - Trace（失败保留）
        - Console / Network 日志收集
        - 失败截图
    """
    trace_dir = ROOT_DIR / "traces"
    trace_dir.mkdir(exist_ok=True)

    # 开启 tracing 便于失败后用 playwright show-trace 分析
    if config.trace_on_failure:
        context.tracing.start(screenshots=True, snapshots=True, sources=True)

    page = context.new_page()
    console_logs: list[str] = []
    network_logs: list[str] = []

    # 监听浏览器控制台输出
    def on_console(msg):
        console_logs.append(f"[{msg.type}] {msg.text}")

    # 监听 API 相关网络响应
    def on_response(response):
        url = response.url
        if "/api/" in url or "/third/" in url:
            network_logs.append(f"{response.request.method} {response.status} {url}")

    page.on("console", on_console)
    page.on("response", on_response)

    yield page

    # 用例结束后的清理与失败处理
    test_name = request.node.name
    failed = request.node.rep_call.failed if hasattr(request.node, "rep_call") else False

    if failed:
        logger.error("用例失败: %s", test_name)
        shot = capture_screenshot(page, test_name)
        if shot:
            allure.attach.file(shot, name="失败截图", attachment_type=allure.attachment_type.PNG)
        save_failure_logs(test_name, console_logs, network_logs)
        if config.trace_on_failure:
            trace_path = trace_dir / f"{test_name}.zip"
            context.tracing.stop(path=str(trace_path))
            allure.attach.file(str(trace_path), name="Playwright Trace", attachment_type=allure.attachment_type.ZIP)
    else:
        if config.trace_on_failure:
            context.tracing.stop()

    page.close()


@pytest.hookimpl(tryfirst=True, hookwrapper=True)
def pytest_runtest_makereport(item, call):
    """保存用例执行结果到 request.node，供 page fixture 判断失败。"""
    outcome = yield
    rep = outcome.get_result()
    setattr(item, f"rep_{rep.when}", rep)


# ---------------------------------------------------------------------------
# 已登录态：API 取 token 写入 localStorage，跳过 UI 登录提速
# ---------------------------------------------------------------------------
@pytest.fixture
def authenticated_page(page: Page, api_client: ApiUtil) -> Page:
    """
    已登录的 page（用例中声明此 fixture 即完成鉴权）

    流程：
        API 登录 → 写入 localStorage token → 进入首页
    """
    login_res = api_client.login(config.test_account, config.test_password)
    assert login_res.get("code") == 0, f"API 登录失败: {login_res}"
    token = login_res["data"]["accessToken"]
    # 后续导航也携带 token（新文档生效）
    page.add_init_script(
        f"() => localStorage.setItem('sportbet:access_token', '{token}')"
    )
    # 当前页面立即写入 token
    page.goto("/login", wait_until="domcontentloaded")
    page.evaluate(f"localStorage.setItem('sportbet:access_token', '{token}')")
    page.goto("/", wait_until="domcontentloaded")
    return page


# ---------------------------------------------------------------------------
# Page Object Fixtures
# ---------------------------------------------------------------------------
@pytest.fixture
def login_page(page: Page) -> LoginPage:
    return LoginPage(page)


@pytest.fixture
def home_page(page: Page) -> HomePage:
    return HomePage(page)


@pytest.fixture
def sport_page(page: Page) -> SportPage:
    return SportPage(page)


@pytest.fixture
def lottery_page(page: Page) -> LotteryPage:
    return LotteryPage(page)


@pytest.fixture
def wallet_page(page: Page) -> WalletPage:
    return WalletPage(page)


@pytest.fixture
def orders_page(page: Page) -> OrdersPage:
    return OrdersPage(page)


@pytest.fixture
def profile_page(page: Page) -> ProfilePage:
    return ProfilePage(page)


@pytest.fixture
def mock_pay_page(page: Page) -> MockPayPage:
    return MockPayPage(page)


# ---------------------------------------------------------------------------
# 测试数据
# ---------------------------------------------------------------------------
@pytest.fixture(scope="session")
def test_data() -> dict:
    """读取 data/users.json 中的钱包、彩票等配置。"""
    path = ROOT_DIR / "data" / "users.json"
    return json.loads(path.read_text(encoding="utf-8"))
