# Stop SportBet dev middleware
param([switch]$RemoveVolumes)

$DeployRoot = Join-Path $PSScriptRoot ".."
Set-Location $DeployRoot

if ($RemoveVolumes) {
    docker compose down -v
    Write-Host "Stopped middleware and removed volumes." -ForegroundColor Yellow
} else {
    docker compose down
    Write-Host "Stopped middleware (volumes kept)." -ForegroundColor Green
}
