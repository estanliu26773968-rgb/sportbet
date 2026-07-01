# Stop SportBet Docker stack
param([switch]$RemoveVolumes)

Set-Location $PSScriptRoot\..

if ($RemoveVolumes) {
    docker compose --profile app down -v
    Write-Host "Stopped and removed volumes." -ForegroundColor Yellow
} else {
    docker compose --profile app down
    Write-Host "Stopped containers (data volumes kept)." -ForegroundColor Green
}
