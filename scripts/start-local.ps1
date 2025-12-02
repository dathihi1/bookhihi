# Start Services Locally Script for BookHiHi
# This script starts services in the correct order

# Set Java 21 as the default
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
Write-Host "Using Java 21 from: $env:JAVA_HOME" -ForegroundColor Gray

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Starting BookHiHi Services Locally" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

Write-Host "`n1. Starting Infrastructure (Docker Compose)..." -ForegroundColor Yellow
Write-Host "   Make sure Docker is running!" -ForegroundColor Gray
Push-Location (Join-Path $PSScriptRoot "..")
docker-compose up -d zookeeper kafka redis mongodb mysql neo4j elasticsearch
Pop-Location

Write-Host "`nWaiting for infrastructure to be ready (30 seconds)..." -ForegroundColor Gray
Start-Sleep -Seconds 30

Write-Host "`n2. Starting Discovery Server (Port 8761)..." -ForegroundColor Yellow
$discoveryProcess = Start-Process -FilePath "java" -ArgumentList "-jar", "discovery-server\target\discovery-server-0.0.1-SNAPSHOT.jar" -WorkingDirectory (Join-Path $PSScriptRoot "..") -PassThru -NoNewWindow

Write-Host "Waiting for Discovery Server to be ready (20 seconds)..." -ForegroundColor Gray
Start-Sleep -Seconds 20

Write-Host "`n3. Starting API Gateway (Port 8888)..." -ForegroundColor Yellow
$gatewayProcess = Start-Process -FilePath "java" -ArgumentList "-jar", "api-gateway\target\api-gateway-0.0.1-SNAPSHOT.jar" -WorkingDirectory (Join-Path $PSScriptRoot "..") -PassThru -NoNewWindow

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "Services Started!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Eureka Dashboard: http://localhost:8761" -ForegroundColor White
Write-Host "API Gateway:      http://localhost:8888" -ForegroundColor White
Write-Host ""
Write-Host "Start other services manually from their directories:" -ForegroundColor Gray
Write-Host "  cd identity-service && mvn spring-boot:run" -ForegroundColor Gray
Write-Host "  cd profile-service && mvn spring-boot:run" -ForegroundColor Gray
Write-Host "  ..." -ForegroundColor Gray
Write-Host ""
Write-Host "Press Ctrl+C to stop the gateway and discovery server" -ForegroundColor Yellow


