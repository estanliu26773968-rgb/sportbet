# SportBet Python Automation

JSON 驱动的百家乐 + Lucky6 + 资金链路 + 风控 API/DB 端到端自动化。

## 前置条件

- Python 3.10+
- API: `http://localhost:8080`
- MySQL: `localhost:3308` / `sportbet` / `sportbet123`
- Redis: `6380`，RabbitMQ: `5672`

## 安装

```powershell
cd sportbet-automation-py
python -m venv .venv
.\.venv\Scripts\activate
pip install -r requirements.txt
```

## 运行

```powershell
# 全量
pytest

# P0
pytest -m P0

# 单用例
pytest -k BC-001

# BC-001 完整示例
pytest cases/test_baccarat.py::test_bc001_banker_win_example

# Allure
pytest --alluredir=reports/allure-results
allure serve reports/allure-results
```

## 工程结构

```
sportbet-automation-py/
├── config/          # settings / env
├── client/          # HTTP + Baccarat API
├── cases/           # pytest 用例（JSON 驱动）
├── core/            # loader / executor / assertion / retry
├── db/              # pymysql 校验
├── data/            # testcases.json
└── utils/           # idempotent / logger
```

## DB 表映射

用户文档名称 → 实际 schema：

| 文档名 | 实际表 |
|--------|--------|
| baccarat_order | `baccarat_bet_order` |
| baccarat_bet_item | `settle_areas_json` 字段 |
| wallet_freeze_record | `wallet_freeze` |
| wallet_ledger | `wallet_ledger` |
| event_outbox | `event_outbox` |

钱包账户类型为 `FIAT`（非 MAIN）。

## 断言来源

所有断言均解析自 JSON `预期结果`，不扩展未定义测试点。

## 稳定性

- 封盘错误 `3003` 自动 retry（tenacity + 轮询）
- 结算等待可配置：`SPORTBET_SETTLEMENT_WAIT_MAX_SEC`（默认 90s）
- 无 backend debugSeed 时，通过多局重试匹配牌面结果

## 环境变量

| 变量 | 默认 |
|------|------|
| SPORTBET_API_BASEURL | http://localhost:8080 |
| SPORTBET_DB_PORT | 3308 |
| SPORTBET_CASE_ID | （空，跑全量） |
| SPORTBET_GROUP | （空） |
