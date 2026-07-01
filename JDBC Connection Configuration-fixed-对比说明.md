# JDBC 练习1 — 原文件 vs 修复版对比

| 文件 | 说明 |
|------|------|
| `JDBC Connection Configuration.jmx` | 原版（保留不动） |
| `JDBC Connection Configuration-fixed.jmx` | 修复版（可运行） |

## 原文件问题清单

### 1. CSV 变量名为空（致命）

```xml
<!-- 原版 line 80 -->
<stringProp name="variableNames"></stringProp>
```

- 登录 Body 使用 `${username}`、`${password}`，但 CSV 未定义变量名
- 结果：账号密码为空 → 登录失败 → `userId` 未提取 → JDBC SQL 中 `${userId}` 不被替换 → MySQL 语法错误

### 2. CSV 路径指向桌面

```text
C:/Users/estan/Desktop/user.csv
```

- 路径可能不存在或与项目账号不一致
- 修复版改用：`sportbet-test/jmeter/users.csv`

### 3. CSV 列名与登录 Body 不一致

- 原版 Body：`${username}` / `${password}`
- 项目 users.csv 表头：`account,password`
- 修复版统一为 `${account}` / `${password}`

### 4. JSR223 断言位置错误

- 原版：JSR223 断言与 JDBC Request **同级**（都在线程组下）
- JMeter 断言必须挂在 **Sampler 子节点** 下才对该请求生效
- 修复版：移到 `JDBC Request` 的 hashTree 内

### 5. 缺少 userId 前置校验

- 原版：userId 为空时直接执行 JDBC，报错信息不直观
- 修复版：JDBC 前增加 JSR223 PreProcessor，userId 无效时提前失败并给出提示

## 运行前置条件

1. 后端：`http://localhost:8080` 已启动
2. MySQL：`localhost:3308`，库 `sportbet`，用户 `sportbet` / `sportbet123`
3. JMeter `lib` 目录已放入 `mysql-connector-j-8.x.jar` 并重启
4. `sportbet-test/jmeter/users.csv` 中账号已在系统注册（如 `jmuser11`）

## 运行方式

1. JMeter 打开 `JDBC Connection Configuration-fixed.jmx`
2. 点击 **测试计划** → 运行
3. 察看结果树应出现：登录 ✓ → 调试取样器 → JDBC Request ✓

## 预期结果

- 登录：`code=0`，`userId` 有值
- JDBC：返回 1 行 login_log
- JSR223 断言：`db_user_id_1 == userId`，`db_status_1 == 1`
