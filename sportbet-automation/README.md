# SportBet Automation (Baccarat + Lucky6)

JSON 驱动的 API + DB 端到端自动化，对应用例文件 `src/test/resources/testcases.json`。

## 前置条件

- Java 17+
- Maven 3.9+
- API: `http://localhost:8080`
- MySQL: `localhost:3308` / `sportbet` / `sportbet123`
- Redis: `6380`，RabbitMQ: `5672`

## 运行

需要 **Java 17**（默认 Maven 可能指向 Java 8）：

```powershell
$env:JAVA_HOME = "D:\java-17"   # 按本机路径调整
cd sportbet-automation
mvn test
mvn test -Dgroup=P0
mvn test -DcaseId=BC-001
mvn test -Dtest=Bc001ExampleTest
mvn allure:serve
```

## 说明

- 断言全部来自 JSON `预期结果`
- 断言包目录为 `assertions/`（Java 保留字 `assert` 不可作包名）
- DB 校验：`baccarat_bet_order`、`wallet_freeze`、`wallet_ledger`、`event_outbox`
- `GET /api/baccarat/orders` 作为 history 接口封装
