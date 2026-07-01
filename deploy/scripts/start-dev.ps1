# SportBet one-command local dev starter (Windows PowerShell)
# Starts Docker middleware + Spring Boot (docker profile) via mvn spring-boot:run
#
# Usage:
#   .\start-dev.ps1              # infra + API
#   .\start-dev.ps1 -InfraOnly   # only mysql/redis/rabbitmq
#   .\start-dev.ps1 -SkipInfra   # only API (infra must already be up)
#
# PowerShell note:
#   Do NOT pass -D properties on the mvn command line (parsed as PS params).
#   This script uses environment variables only.

param(
    [switch]$InfraOnly,
    [switch]$SkipInfra,
    [int]$MysqlHostPort = 3308,
    [int]$RedisHostPort = 6380,
    [int]$RabbitHostPort = 5672,
    [int]$ApiPort = 8080
)

$ErrorActionPreference = "Stop"

$DeployRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$ServerRoot = (Resolve-Path (Join-Path $DeployRoot "..\sportbet-server")).Path
$ApiModule  = Join-Path $ServerRoot "sportbet-api"
$ComposeFile = Join-Path $DeployRoot "docker-compose.yml"

function Write-Step([string]$Message) {
    Write-Host "==> $Message" -ForegroundColor Cyan
}

function Wait-ContainerHealthy {
    param(
        [string]$ContainerName,
        [int]$TimeoutSeconds = 180
    )
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $status = docker inspect --format "{{if .State.Health}}{{.State.Health.Status}}{{else}}running{{end}}" $ContainerName 2>$null
        if ($status -eq "healthy" -or $status -eq "running") {
            return $true
        }
        Start-Sleep -Seconds 3
    }
    throw "Container '$ContainerName' not healthy within ${TimeoutSeconds}s"
}

Write-Host ""
Write-Host "SportBet Dev Launcher" -ForegroundColor Green
Write-Host "Profile: docker | Middleware: Docker | API: mvn spring-boot:run" -ForegroundColor Green
Write-Host ""

if (-not $SkipInfra) {
    Write-Step "Starting middleware (mysql, redis, rabbitmq)"
    Push-Location $DeployRoot
    docker compose -f $ComposeFile up -d mysql redis rabbitmq
    if ($LASTEXITCODE -ne 0) {
        Pop-Location
        throw "docker compose up failed"
    }

    Write-Step "Waiting for middleware health checks"
    Wait-ContainerHealthy -ContainerName "sportbet-mysql" -TimeoutSeconds 180 | Out-Null
    Wait-ContainerHealthy -ContainerName "sportbet-redis" -TimeoutSeconds 60 | Out-Null
    Wait-ContainerHealthy -ContainerName "sportbet-rabbitmq" -TimeoutSeconds 120 | Out-Null
    Pop-Location

    Write-Host "Middleware ready." -ForegroundColor Green
    Write-Host "  MySQL:    127.0.0.1:$MysqlHostPort (sportbet / sportbet123) — Navicat use this port, not 3307" -ForegroundColor DarkGray
    Write-Host "  Redis:    localhost:$RedisHostPort" -ForegroundColor DarkGray
    Write-Host "  RabbitMQ: localhost:$RabbitHostPort, UI http://localhost:15672 (admin / admin)" -ForegroundColor DarkGray
    Write-Host ""
}

if ($InfraOnly) {
    Write-Host "InfraOnly mode: Spring Boot not started." -ForegroundColor Yellow
    exit 0
}

Write-Step "Configuring Spring Boot environment (no Maven -D flags)"
$env:SPRING_PROFILES_ACTIVE = "docker"
$env:SPORTBET_MYSQL_HOST = "localhost"
$env:SPORTBET_MYSQL_PORT = "$MysqlHostPort"
$env:SPORTBET_MYSQL_USER = "sportbet"
$env:SPORTBET_MYSQL_PASSWORD = "sportbet123"
$env:SPORTBET_REDIS_HOST = "localhost"
$env:SPORTBET_REDIS_PORT = "$RedisHostPort"
$env:SPORTBET_RABBITMQ_HOST = "localhost"
$env:SPORTBET_RABBITMQ_PORT = "$RabbitHostPort"
$env:SPORTBET_RABBITMQ_USER = "admin"
$env:SPORTBET_RABBITMQ_PASSWORD = "admin"
$env:SERVER_PORT = "$ApiPort"

Write-Step "Starting sportbet-api (mvn spring-boot:run)"
Push-Location $ApiModule

# IMPORTANT: no -D arguments — PowerShell treats them as native parameters and breaks Maven lifecycle parsing.
& mvn spring-boot:run
$exitCode = $LASTEXITCODE
Pop-Location
exit $exitCode
