# SportBet Pytest 自动化测试工程



数据驱动测试架构：用例数据在 `data/`，数据库生命周期在 `db/`，pytest 入口在 `cases/`。



## 目录结构



```

sportbet-test/

├── cases/              # pytest 执行入口（薄层）

├── data/

│   ├── cases/          # 测试用例 JSON（按模块拆分）

│   ├── fixtures/       # 模板与默认测试数据

│   └── config.yaml     # 环境与路径配置

├── db/

│   ├── db_client.py    # DB 连接

│   ├── cleaner.py      # 数据清理

│   └── seeds/          # 测试初始化 SQL

├── core/               # ApiClient, ContextMemory

├── engine/             # FlowEngine, AssertEngine

├── parser/             # data/cases/*.json 解析

├── api/                # 业务域 API 封装

├── common/             # async_wait, idempotency, exceptions

├── utils/              # sign, trace, logger

└── tools/              # Postman / 生成脚本（不参与 pytest 执行）

```



## 安装



```bash

cd sportbet-test

pip install -r requirements.txt

```



## 前置条件



1. SportBet API 已启动：`http://localhost:8080`

2. MySQL 可访问（默认 `localhost:3308`，用户 `sportbet/sportbet123`）

3. 已导入种子数据：`db/seeds/seed-smoke-data.sql`

4. RabbitMQ 运行中（异步结算）



环境变量覆盖：



```bash

set SPORTBET_API_URL=http://localhost:8080

set SPORTBET_DB_PORT=3308

```



## 运行



```bash

# 全链路资金测试

pytest cases/test_full_flow.py -m full_flow -v



# Allure 报告

pytest cases/test_full_flow.py --alluredir=allure-results

allure serve allure-results



# 仅单元级（无需 DB/API）

pytest cases/test_full_flow.py::TestFullFlow::test_flow_engine_fail_fast -v

```



## 核心能力



| 模块 | 文件 | 说明 |

|------|------|------|

| Data Cleaner | `db/cleaner.py` | `clear_user_data(user_id)` |

| Async Watcher | `common/async_wait_util.py` | `wait_for(condition_fn)` |

| Idempotency | `common/idempotency.py` | 支付回调重复验证 |

| Context | `core/context.py` | 全链路状态 set/get/clear |

| Flow Engine | `engine/flow_engine.py` | 任一步失败立即中断 |

| Assert Engine | `engine/assert_engine.py` | API/DB/异步断言 |


