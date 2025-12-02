# Start All BookHiHi Services Script
# This script starts all services needed for development

param(
    [switch]$SkipInfra,
    [switch]$BuildFirst
)

# Set Java 21 as the default
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$projectRoot = Split-Path -Parent $PSScriptRoot

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  BookHiHi - Start All Services" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Build if requested
if ($BuildFirst) {
    Write-Host "[1] Building services first..." -ForegroundColor Yellow
    & "$PSScriptRoot\build-all.ps1"
    Write-Host ""
}

# Start infrastructure
if (-not $SkipInfra) {
    Write-Host "[2] Starting infrastructure (Docker Compose)..." -ForegroundColor Yellow
    Push-Location $projectRoot
    docker-compose up -d zookeeper kafka redis mongodb mysql neo4j
    Pop-Location
    
    Write-Host "Waiting for infrastructure to be ready (30s)..." -ForegroundColor Gray
    Start-Sleep -Seconds 30
}

# Start services
$services = @(
    @{ Name = "Discovery Server"; Port = 8761; Jar = "discovery-server\target\discovery-server-0.0.1-SNAPSHOT.jar" },
    @{ Name = "API Gateway"; Port = 8888; Jar = "api-gateway\target\api-gateway-0.0.1-SNAPSHOT.jar" },
    @{ Name = "Identity Service"; Port = 8080; Jar = "identity-service\target\identity-service-0.0.1-SNAPSHOT.jar" },
    @{ Name = "Profile Service"; Port = 8083; Jar = "profile-service\target\profile-service-0.0.1-SNAPSHOT.jar" },
    @{ Name = "Book Service"; Port = 8082; Jar = "book-service\target\book-service-0.0.1-SNAPSHOT.jar" },
    @{ Name = "Chapter Service"; Port = 8090; Jar = "chapter-service\target\chapter-service-0.0.1-SNAPSHOT.jar" },
    @{ Name = "Comment Service"; Port = 8089; Jar = "comment-service\target\comment-service-0.0.1-SNAPSHOT.jar" }
)

$processes = @()

foreach ($service in $services) {
    $jarPath = Join-Path $projectRoot $service.Jar
    
    if (Test-Path $jarPath) {
        Write-Host "Starting $($service.Name) on port $($service.Port)..." -ForegroundColor Yellow
        
        $proc = Start-Process -FilePath "java" `
            -ArgumentList "-jar", $jarPath `
            -WorkingDirectory $projectRoot `
            -PassThru -NoNewWindow
        
        $processes += @{ Name = $service.Name; Process = $proc }
        
        # Wait a bit between services
        Start-Sleep -Seconds 5
    } else {
        Write-Host "Skipping $($service.Name) - JAR not found: $jarPath" -ForegroundColor Gray
    }
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  All Services Started!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Service URLs:" -ForegroundColor White
Write-Host "  Eureka Dashboard:  http://localhost:8761" -ForegroundColor Gray
Write-Host "  API Gateway:       http://localhost:8888" -ForegroundColor Gray
Write-Host "  Identity Service:  http://localhost:8080/identity" -ForegroundColor Gray
Write-Host "  Profile Service:   http://localhost:8083/profile" -ForegroundColor Gray
Write-Host "  Book Service:      http://localhost:8082/book" -ForegroundColor Gray
Write-Host "  Chapter Service:   http://localhost:8090/chapter" -ForegroundColor Gray
Write-Host "  Comment Service:   http://localhost:8089/comment" -ForegroundColor Gray
Write-Host ""
Write-Host "Web App: http://localhost:5173" -ForegroundColor Cyan
Write-Host ""
Write-Host "To seed sample data, run:" -ForegroundColor Yellow
Write-Host "  .\scripts\seed-data.ps1" -ForegroundColor Gray
Write-Host ""
Write-Host "Press Ctrl+C to stop all services..." -ForegroundColor Yellow

# Wait for Ctrl+C
try {
    while ($true) {
        Start-Sleep -Seconds 5
    }
} finally {
    Write-Host "`nStopping services..." -ForegroundColor Yellow
    foreach ($p in $processes) {
        if ($p.Process -and !$p.Process.HasExited) {
            Stop-Process -Id $p.Process.Id -Force -ErrorAction SilentlyContinue
            Write-Host "Stopped $($p.Name)" -ForegroundColor Gray
        }
    }
}

