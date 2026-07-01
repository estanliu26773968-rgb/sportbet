# SportBet Server

Spring Boot 3.x multi-module backend for the SportBet platform.

## Module Structure

```
sportbet-server/
├── sportbet-common        # Shared configs, utils, exceptions
├── sportbet-auth          # JWT + Spring Security
├── sportbet-user          # User center
├── sportbet-wallet        # Unified wallet / Account Ledger ★
├── sportbet-payment       # Fiat payment
├── sportbet-crypto        # USDT crypto wallet
├── sportbet-sportsbook    # Sports betting
├── sportbet-casino        # Live casino
├── sportbet-slot          # Slot games
├── sportbet-lottery       # Lottery
├── sportbet-activity      # Promotions
├── sportbet-agent         # Multi-level agent
├── sportbet-thirdparty    # External adapters
├── sportbet-scheduler     # Scheduled jobs
├── sportbet-admin         # Admin APIs
└── sportbet-api           # Bootstrap / entry point
```

## Prerequisites

- JDK 17+
- Maven 3.9+
- Docker Desktop (for MySQL, Redis, RabbitMQ, MinIO)

## Quick Start (one command)

### Windows PowerShell

```powershell
cd d:\sport\deploy\scripts
.\start-dev.ps1
```

Starts Docker middleware (MySQL / Redis / RabbitMQ) and runs `mvn spring-boot:run` with profile `docker`.
**No Maven `-D` flags** — PowerShell parses them as native parameters and breaks lifecycle phases.

### Linux / macOS

```bash
cd deploy/scripts
chmod +x start-dev.sh
./start-dev.sh
```

### Manual API only (middleware already running)

```powershell
cd d:\sport\deploy\scripts
.\start-dev.ps1 -SkipInfra
```

Or set env vars and run from `sportbet-api`:

```powershell
$env:SPRING_PROFILES_ACTIVE = "docker"
$env:SPORTBET_MYSQL_HOST = "localhost"
$env:SPORTBET_MYSQL_PORT = "3308"
$env:SPORTBET_REDIS_HOST = "localhost"
$env:SPORTBET_REDIS_PORT = "6380"
$env:SPORTBET_RABBITMQ_HOST = "localhost"
cd d:\sport\sportbet-server\sportbet-api
mvn spring-boot:run
```

### IntelliJ IDEA (alternative)

1. Run `.\start-dev.ps1 -InfraOnly` for middleware only
2. Open `sportbet-server\pom.xml` in IDEA, SDK **Java 17**
3. Run `com.sportbet.SportBetApplication` with env vars above and profile `docker`

### 4. Verify

| Endpoint | URL |
|----------|-----|
| Health | http://localhost:8080/api/health |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI | http://localhost:8080/v3/api-docs |

## Build

```bash
cd sportbet-server
mvn clean package -DskipTests
```

## Docker (full stack)

```bash
cd deploy
docker compose --profile full up -d --build
```

## Configuration

| File | Purpose |
|------|---------|
| `sportbet-api/src/main/resources/application.yml` | Base config |
| `application-dev.yml` | Local development |
| `application-prod.yml` | Production (env vars) |

## Fund Rule

**All balance changes MUST go through `wallet_ledger`.** No module may directly update `wallet_account.balance`.
