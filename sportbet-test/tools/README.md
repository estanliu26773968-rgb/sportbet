# SportBet 辅助开发工具（不参与 pytest 执行）

Postman Collection、环境文件与手工冒烟脚本，仅供开发/调试使用。

## 文件清单

| 文件 | 说明 |
|------|------|
| `postman_collection.json` | 主 Collection（含 Smoke Flow） |
| `SportBet-local.postman_environment.json` | 本地环境 `http://localhost:8080` |
| `SportBet-dev.postman_environment.json` | 开发环境 |
| `SportBet-test.postman_environment.json` | 测试环境 |
| `run_smoke_test.py` | Python 版 Smoke 脚本（等价 Postman Runner） |
| `generate_postman.py` | Collection 生成脚本 |
| `generate_test_cases.py` | 用例资产生成脚本（输出至 `docs/`） |

种子 SQL 已迁至 **`../db/seeds/`**，不在本目录。

## 快速开始

1. 启动依赖：MySQL、Redis、RabbitMQ，并运行 `sportbet-server`
2. 导入种子数据：

```bash
mysql -u sportbet -p sportbet < ../db/seeds/seed-smoke-data.sql
```

3. Postman → Import → 导入 `postman_collection.json` + 选择环境（推荐 **SportBet-local**）
4. 运行 **Smoke Flow** 文件夹（Collection Runner，顺序执行）

或使用 Python 脚本：

```bash
python run_smoke_test.py
```

## Smoke Flow

```
注册 → 登录 → 发起充值 → 模拟支付回调 → 查询余额
  → 查询赛事 → 查询赔率 → 体育下注 → 赛果回调 → 查询账变
```

**前置条件**

- 已执行 `db/seeds/seed-smoke-data.sql`（否则体育下注无赛事数据）
- RabbitMQ 已启动（赛果回调后结算为异步 MQ 消费）
