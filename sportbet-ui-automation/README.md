# SportBet UI 自动化测试（Python）

基于 **Python 3.11+、Playwright、Pytest、Allure** 的企业级 UI 自动化框架，面向 `sportbet-web`（Vue 3 + Element Plus）。

## 项目介绍

本框架用于 SportBet 用户端核心链路自动化：

- 登录 / 退出 / 首页余额
- 足球赛前、滚球、串关下注
- 彩票单式、包号导入
- 充值、提现、资金流水
- 注单查询

设计采用 **Page Object Model（POM）**，Locator 基于页面扫描（`mcp/element-inventory.json`），优先 `getByRole` / `getByLabel`，禁止 XPath。

## 环境搭建

### 前置条件

1. Python 3.11+
2. 后端 `http://localhost:8080`
3. 前端 `http://127.0.0.1:3000`
4. MySQL `localhost:3308`，库 `sportbet`
5. 测试账号 `jmuser11` / `Abc12345` 已注册
6. 建议执行种子：`sportbet-test/db/seeds/seed-smoke-data.sql`

### 安装

```bash
cd sportbet-ui-automation
python -m venv .venv

# Windows
.venv\Scripts\activate
# Linux/macOS
# source .venv/bin/activate

pip install -r requirements.txt
playwright install chromium
```

复制并编辑 `.env`（已提供默认 dev 配置）。

## 框架结构

```
sportbet-ui-automation/
├── pages/              # Page Object（login_page.py 等）
├── tests/              # Pytest 用例（smoke/sport/lottery/wallet/regression）
├── utils/              # API、DB、日志、截图、断言
├── data/               # 测试数据 JSON、包号文本
├── mcp/                # 页面扫描清单（保留）
├── reports/            # Allure 结果与报告
├── screenshots/        # 失败截图
├── videos/             # 失败录屏
├── traces/             # Playwright Trace
├── conftest.py         # Fixture、浏览器、失败归档
├── pytest.ini          # Pytest / Allure 配置
├── requirements.txt
└── .env
```

## 执行方式

| 命令 | 说明 |
|------|------|
| `pytest` | 全量用例（Headless Chrome） |
| `pytest -m smoke` | P0 冒烟 |
| `pytest -m sport` | 体育模块 |
| `pytest -m lottery` | 彩票模块 |
| `pytest -m wallet` | 资金模块 |
| `pytest -m regression` | 回归 |
| `pytest --headed` | 有界面 |
| `pytest -n 2` | pytest-xdist 并行 2 进程 |
| `pytest tests/smoke/test_login_success.py -v` | 单条用例 |

多环境：

```bash
# Windows PowerShell
$env:ENV="test"; pytest -m smoke
```

## Allure 报告

```bash
pytest -m smoke
allure serve reports/allure-results
# 或生成静态报告
allure generate reports/allure-results -o reports/allure-report --clean
allure open reports/allure-report
```

失败时自动附加：截图、Trace、控制台与网络日志（`reports/failure-logs/`）。

## 用例清单（20 条）

| 编号 | 文件 | 说明 |
|------|------|------|
| P0-001 | tests/smoke/test_login_success.py | 登录成功 |
| P0-002 | tests/smoke/test_login_failure.py | 登录失败 |
| P0-003 | tests/smoke/test_logout.py | 退出登录 |
| P0-004 | tests/smoke/test_home_balance.py | 首页余额 |
| SP-001 | tests/sport/test_sp001_prematch.py | 赛前下注 |
| SP-002 | tests/sport/test_sp002_live.py | 滚球下注 |
| SP-003 | tests/sport/test_sp003_parlay.py | 串关 |
| SP-004 | tests/sport/test_sp004_double_click.py | 重复点击 |
| SP-005 | tests/sport/test_sp005_insufficient_balance.py | 余额不足 |
| LOT-001 | tests/lottery/test_lot001_single.py | 单式 |
| LOT-002 | tests/lottery/test_lot002_package_import.py | 包号 5 注 |
| LOT-003 | tests/lottery/test_lot003_package_100.py | 包号 100 注 |
| LOT-006~008 | tests/lottery/test_lot006~008 | 包号校验 |
| WAL-001~003,005 | tests/wallet/ | 充值提现 |
| P0-010 | tests/regression/test_orders_query.py | 注单查询 |

## 常见问题

**Q: `User jmuser11 不存在`**  
A: 先注册账号或执行测试数据种子。

**Q: API 返回 code=1001**  
A: 钱包余额接口需传 `userId`，已封装在 `ApiUtil.get_balance(user_id)`。

**Q: 滚球用例失败**  
A: 需 DEV 比赛模拟器；确认后端 `/third/sportsbook/simulator` 可用。

**Q: LOT-003 很慢**  
A: 100 注串行提交，可单独执行：`pytest tests/lottery/test_lot003_package_100.py`

**Q: WAL-003 被 skip**  
A: USDT 余额不足，需先充值或 mock。

## 维护说明

- Locator 变更：先查 `mcp/element-inventory.json`，再改对应 `pages/*.py`
- 新增用例：放 `tests/` 对应模块，使用 `authenticated_page` fixture 跳过 UI 登录
- 代码注释要求：文件头、类、方法、关键步骤均有中文说明（教学级可读性）

维护人：SportBet Automation
