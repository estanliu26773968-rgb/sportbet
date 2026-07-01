# Local SportBet API starter (Windows)
# Detects Docker middleware ports and starts sportbet-api JAR.
#
# Usage: .\scripts\start-api-local.ps1

$ErrorActionPreference = "Stop"

$ApiModule = Join-Path $PSScriptRoot "..\sportbet-api"
$Jar = Join-Path $ApiModule "target\sportbet-api-1.0.0-SNAPSHOT.jar"

if (-not (Test-Path $Jar)) {
    Write-Host "JAR not found. Building..." -ForegroundColor Yellow
    Push-Location (Join-Path $PSScriptRoot "..")
    if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "D:\java-17" }
    mvn -q -pl sportbet-api -am package -DskipTests
    Pop-Location
}

function Test-Port([int]$Port) {
    return (Test-NetConnection -ComputerName 127.0.0.1 -Port $Port -WarningAction SilentlyContinue).TcpTestSucceeded
}

$mysqlPort = if (Test-Port 3308) { 3308 } else { 3306 }
$redisPort = if (Test-Port 6530) { 6530 } elseif (Test-Port 6380) { 6380 } else { 6379 }
$redisPassword = if ($redisPort -eq 6379) { "pass4Redis" } else { "" }

Write-Host "Starting SportBet API" -ForegroundColor Green
Write-Host "  MySQL:  localhost:$mysqlPort" -ForegroundColor DarkGray
Write-Host "  Redis:  localhost:$redisPort" -ForegroundColor DarkGray
Write-Host "  Rabbit: localhost:5672 (admin/admin)" -ForegroundColor DarkGray
Write-Host "  API:    http://localhost:8080" -ForegroundColor DarkGray

$env:SPRING_PROFILES_ACTIVE = "docker"
$env:SPORTBET_MYSQL_HOST = "localhost"
$env:SPORTBET_MYSQL_PORT = "$mysqlPort"
$env:SPORTBET_MYSQL_USER = "sportbet"
$env:SPORTBET_MYSQL_PASSWORD = "sportbet123"
$env:SPORTBET_REDIS_HOST = "localhost"
$env:SPORTBET_REDIS_PORT = "$redisPort"
$env:SPORTBET_RABBITMQ_HOST = "localhost"
$env:SPORTBET_RABBITMQ_USER = "admin"
$env:SPORTBET_RABBITMQ_PASSWORD = "admin"

$args = @("-jar", $Jar)
if ($redisPassword) {
    $args += "--spring.data.redis.password=$redisPassword"
}

Push-Location $ApiModule
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "D:\java-17" }
& java @args
Pop-Location
