# SportBet Docker one-click starter (Windows PowerShell)
param(
    [switch]$WithApp,
    [switch]$Rebuild
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot\..

Write-Host "=== SportBet Docker Starter ===" -ForegroundColor Cyan

if ($WithApp) {
    Write-Host "[1/3] Maven package..." -ForegroundColor Yellow
    Push-Location ..\sportbet-server
    mvn clean package -DskipTests -pl sportbet-api -am
    if ($LASTEXITCODE -ne 0) { Pop-Location; exit 1 }
    Pop-Location

    if ($Rebuild) {
        Write-Host "[2/3] Docker build API..." -ForegroundColor Yellow
        docker compose --profile app build sportbet-api
    }

    Write-Host "[3/3] Start full stack..." -ForegroundColor Yellow
    docker compose --profile app up -d
} else {
    Write-Host "Starting infrastructure only (mysql, redis, rabbitmq)..." -ForegroundColor Yellow
    docker compose up -d mysql redis rabbitmq
}

Write-Host ""
Write-Host "MySQL:     localhost:3308  (sportbet / sportbet123, root / root123)" -ForegroundColor Green
Write-Host "Redis:     localhost:6380" -ForegroundColor Green
Write-Host "RabbitMQ:  localhost:5672, UI http://localhost:15672 (admin / admin)" -ForegroundColor Green
if ($WithApp) {
    Write-Host "API:       http://localhost:8080/api/health" -ForegroundColor Green
    Write-Host "Swagger:   http://localhost:8080/swagger-ui.html" -ForegroundColor Green
}
Write-Host ""
docker compose ps
