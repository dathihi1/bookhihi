# Build All Services Script for BookHiHi
# Run this script from the project root directory

# Set Java 21 as the default for building
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
Write-Host "Using Java 21 from: $env:JAVA_HOME" -ForegroundColor Gray

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Building BookHiHi Microservices" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

$services = @(
    "discovery-server",
    "api-gateway",
    "identity-service",
    "profile-service",
    "book-service",
    "chapter-service",
    "comment-service",
    "chat-service",
    "notification-service",
    "file-service",
    "post-service",
    "reading-progress-service",
    "recommendation-service"
)

$failed = @()

foreach ($service in $services) {
    $servicePath = Join-Path $PSScriptRoot "..\$service"
    
    if (Test-Path $servicePath) {
        Write-Host "`nBuilding $service..." -ForegroundColor Yellow
        
        Push-Location $servicePath
        try {
            & mvn clean package -DskipTests
            if ($LASTEXITCODE -ne 0) {
                Write-Host "Failed to build $service" -ForegroundColor Red
                $failed += $service
            } else {
                Write-Host "$service built successfully!" -ForegroundColor Green
            }
        }
        finally {
            Pop-Location
        }
    } else {
        Write-Host "Skipping $service (directory not found)" -ForegroundColor Gray
    }
}

Write-Host "`n========================================" -ForegroundColor Cyan
if ($failed.Count -gt 0) {
    Write-Host "Build completed with errors!" -ForegroundColor Red
    Write-Host "Failed services: $($failed -join ', ')" -ForegroundColor Red
} else {
    Write-Host "All services built successfully!" -ForegroundColor Green
}
Write-Host "========================================" -ForegroundColor Cyan


