# SportBet Docker 部署指南

本方案支持 **Windows / Linux / macOS** 本地一键启动完整依赖环境，并运行 Spring Boot API。适用于本地开发、集成测试、Jenkins / GitHub Actions CI/CD。

---

## 一、组件与端口

| 服务 | 镜像 | 容器名 | 宿主机端口 | 说明 |
|------|------|--------|-----------|------|
| MySQL 8 | `mysql:8.0` | sportbet-mysql | **3306** | 库名 `sportbet`，自动执行 `deploy/mysql/init/*.sql` |
| Redis 7 | `redis:7-alpine` | sportbet-redis | **6379** | AOF 持久化 |
| RabbitMQ 3 | `rabbitmq:3-management` | sportbet-rabbitmq | **5672** / **15672** | 管理台账号 `admin` / `admin` |
| SportBet API | 自构建 | sportbet-api | **8080** | Profile: `docker` |

### 端口冲突说明（Windows 常见）

若启动失败并提示 `port is already allocated`：

| 端口 | 可能占用程序 | 处理 |
|------|-------------|------|
| 3306 | 本地 MySQL / XAMPP / WAMP | 停止本地 MySQL，或修改 compose 为 `"3307:3306"` 并同步改本地 JDBC |
| 6379 | 本地 Redis | 停止本地 Redis，或改为 `"6380:6379"` |
| 5672 / 15672 | 其他 RabbitMQ | 停止冲突服务或改映射端口 |
| 8080 | IIS / Tomcat / 其他 Spring 应用 | 改为 `"8081:8080"` |

修改端口后，**仅影响宿主机访问**；容器内 `application-docker.yml` 仍使用服务名 `mysql` / `redis` / `rabbitmq`，无需改动。

---

## 二、前置条件

- Docker Desktop（Windows）或 Docker Engine 24+
- Docker Compose v2（`docker compose` 命令）
- JDK 17 + Maven 3.9+（本地打包方式需要）

验证：

```powershell
docker --version
docker compose version
java -version
mvn -version
```

---

## 三、方式 A — 推荐：分步启动（本地 mvn 打包 + Docker 运行）

### 步骤 1：启动基础设施

```powershell
cd d:\sport\deploy
docker compose up -d mysql redis rabbitmq
```

等待健康检查通过：

```powershell
docker compose ps
```

MySQL 首次启动会执行初始化 SQL（约 30–90 秒）。

### 步骤 2：Maven 打包

```powershell
cd d:\sport\sportbet-server
mvn clean package -DskipTests -pl sportbet-api -am
```

确认生成：`sportbet-server\sportbet-api\target\sportbet-api-1.0.0-SNAPSHOT.jar`

### 步骤 3：构建 API 镜像

```powershell
cd d:\sport\sportbet-server\sportbet-api
docker build -t sportbet-api:latest .
```

### 步骤 4：运行 API 容器

**方式 4a — docker run（加入 compose 网络）：**

```powershell
docker run -d --name sportbet-api `
  --network sportbet_sportbet-net `
  -p 8080:8080 `
  -e SPRING_PROFILES_ACTIVE=docker `
  -e TZ=Asia/Shanghai `
  sportbet-api:latest
```

**方式 4b — docker compose（推荐）：**

```powershell
cd d:\sport\deploy
docker compose --profile app up -d sportbet-api
```

> `sportbet-api` 服务依赖已健康的 mysql / redis / rabbitmq，并使用 `application-docker.yml`（全部指向 Docker 服务名，**不使用 localhost**）。

### 步骤 5：健康检查

```powershell
curl http://localhost:8080/api/health
curl http://localhost:8080/actuator/health
```

预期：`status` 为 `UP`。

Swagger：`http://localhost:8080/swagger-ui.html`  
RabbitMQ 管理台：`http://localhost:15672`（admin / admin）

---

## 四、方式 B — 一键全栈（compose profile app）

```powershell
cd d:\sport\sportbet-server
mvn clean package -DskipTests -pl sportbet-api -am

cd d:\sport\deploy
docker compose --profile app up -d --build
```

---

## 五、方式 C — CI/CD 多阶段构建（无需本地 mvn）

从仓库根目录构建（Docker 内完成 Maven 编译）：

```powershell
cd d:\sport
docker build -f deploy/docker/Dockerfile -t sportbet-api:ci .
docker run -d --name sportbet-api --network sportbet_sportbet-net -p 8080:8080 sportbet-api:ci
```

---

## 六、停止与清理

```powershell
cd d:\sport\deploy
docker compose --profile app down
# 仅停基础设施
docker compose down

# 删除数据卷（会清空 MySQL/Redis/RabbitMQ 数据）
docker compose down -v
```

---

## 七、配置文件说明

| 文件 | 作用 |
|------|------|
| `deploy/docker-compose.yml` | MySQL / Redis / RabbitMQ / API 编排 |
| `sportbet-api/Dockerfile` | 运行时镜像（需先 `mvn package`） |
| `deploy/docker/Dockerfile` | CI 多阶段镜像（容器内 mvn） |
| `sportbet-api/.../application-docker.yml` | Docker 环境配置（host 为服务名） |
| `deploy/mysql/init/*.sql` | 数据库初始化脚本 |

### application-docker.yml 连接目标

```
MySQL:    mysql:3306/sportbet  (sportbet / sportbet123)
Redis:    redis:6379
RabbitMQ: rabbitmq:5672        (admin / admin)
```

---

## 八、常见问题排查

### 1. MySQL 连接失败

**现象：** `Communications link failure` / `Connection refused` / `Access denied`

**排查：**

```powershell
docker compose logs mysql
docker exec -it sportbet-mysql mysql -usportbet -psportbet123 -e "SHOW DATABASES;"
```

**解决：**

- 确认 `docker compose ps` 中 mysql 为 `healthy`
- API 必须使用 profile `docker`（连接 `mysql` 而非 `localhost`）
- 若改过 MySQL 数据卷且 schema 损坏：`docker compose down -v` 后重新 `up`
- 等待 init SQL 执行完成（查看日志 `docker-entrypoint-initdb.d`）

### 2. Redis 连接失败

**现象：** `Unable to connect to Redis` / `Connection refused: redis/6379`

**排查：**

```powershell
docker compose logs redis
docker exec -it sportbet-redis redis-cli ping
```

**解决：**

- 确认 redis 容器 healthy
- 确认 API 与 redis 在同一 network（`sportbet_sportbet-net`）
- Windows 防火墙一般不影响 Docker 内部网络

### 3. RabbitMQ 连接失败

**现象：** `ACCESS_REFUSED` / `Authentication failure` / `Unknown host rabbitmq`

**排查：**

```powershell
docker compose logs rabbitmq
docker exec sportbet-rabbitmq rabbitmq-diagnostics ping
```

浏览器打开 `http://localhost:15672`，使用 **admin / admin** 登录。

**解决：**

- `application-docker.yml` 账号必须为 `admin` / `admin`（与 compose 一致）
- `virtual-host` 使用 `/`（默认）
- 若曾用旧卷（旧账号 sportbet）：`docker compose down -v` 重建 rabbitmq 卷
- 确认 API 容器能解析 `rabbitmq`：`docker exec sportbet-api getent hosts rabbitmq`

### 4. API 启动慢 / 健康检查失败

- 首次启动需等待 Flyway/MyBatis、MQ 监听器初始化，约 60–120 秒
- 查看日志：`docker logs -f sportbet-api`
- 确认依赖服务均已 healthy 后再启动 API

### 5. Windows 路径与换行符

- SQL 挂载使用 `deploy/mysql/init`，确保 Docker Desktop 已共享 `d:\sport` 盘符
- 若 init 脚本未执行，检查文件是否为 UTF-8，避免 BOM 导致 SQL 报错

---

## 九、CI/CD 集成

### GitHub Actions

见 `.github/workflows/docker-ci.yml`：构建 jar → 构建镜像 → 启动 compose → 健康检查。

### Jenkins

见 `deploy/Jenkinsfile`：Pipeline 含 checkout、mvn package、docker build、compose up、curl health。

---

## 十、默认账号汇总

| 组件 | 账号 | 密码 |
|------|------|------|
| MySQL root | root | root123 |
| MySQL app | sportbet | sportbet123 |
| RabbitMQ | admin | admin |
| Redis | 无密码 | - |

生产环境务必修改所有默认密码与 JWT Secret。
