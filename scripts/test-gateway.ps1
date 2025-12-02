# Test API Gateway Script for BookHiHi
# This script tests the API Gateway endpoints and features

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Testing BookHiHi API Gateway" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

$gatewayUrl = "http://localhost:8888"
$eurekaUrl = "http://localhost:8761"

# Test 1: Check Eureka Dashboard
Write-Host "`n[Test 1] Checking Eureka Dashboard..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "$eurekaUrl/actuator/health" -UseBasicParsing -TimeoutSec 5
    if ($response.StatusCode -eq 200) {
        Write-Host "  Eureka is healthy!" -ForegroundColor Green
    }
} catch {
    Write-Host "  Eureka is not responding. Make sure discovery-server is running." -ForegroundColor Red
}

# Test 2: Check API Gateway Health
Write-Host "`n[Test 2] Checking API Gateway Health..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "$gatewayUrl/actuator/health" -UseBasicParsing -TimeoutSec 5
    if ($response.StatusCode -eq 200) {
        Write-Host "  API Gateway is healthy!" -ForegroundColor Green
        $health = $response.Content | ConvertFrom-Json
        Write-Host "  Status: $($health.status)" -ForegroundColor White
    }
} catch {
    Write-Host "  API Gateway is not responding. Make sure api-gateway is running." -ForegroundColor Red
}

# Test 3: Check Gateway Routes
Write-Host "`n[Test 3] Checking Gateway Routes..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "$gatewayUrl/actuator/gateway/routes" -UseBasicParsing -TimeoutSec 5
    if ($response.StatusCode -eq 200) {
        $routes = $response.Content | ConvertFrom-Json
        Write-Host "  Found $($routes.Count) routes configured:" -ForegroundColor Green
        foreach ($route in $routes) {
            Write-Host "    - $($route.route_id): $($route.uri)" -ForegroundColor White
        }
    }
} catch {
    Write-Host "  Could not fetch gateway routes." -ForegroundColor Red
}

# Test 4: Check Response Headers (Request/Response Transformation)
Write-Host "`n[Test 4] Testing Request/Response Transformation..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "$gatewayUrl/actuator/health" -UseBasicParsing -TimeoutSec 5
    
    $requestId = $response.Headers["X-Request-ID"]
    $correlationId = $response.Headers["X-Correlation-ID"]
    $responseTime = $response.Headers["X-Response-Time"]
    $gatewayVersion = $response.Headers["X-Gateway-Version"]
    
    if ($requestId) {
        Write-Host "  X-Request-ID: $requestId" -ForegroundColor Green
    }
    if ($correlationId) {
        Write-Host "  X-Correlation-ID: $correlationId" -ForegroundColor Green
    }
    if ($responseTime) {
        Write-Host "  X-Response-Time: $responseTime" -ForegroundColor Green
    }
    if ($gatewayVersion) {
        Write-Host "  X-Gateway-Version: $gatewayVersion" -ForegroundColor Green
    }
} catch {
    Write-Host "  Could not test transformation headers." -ForegroundColor Red
}

# Test 5: Check Redis Connection (for caching)
Write-Host "`n[Test 5] Checking Redis Connection..." -ForegroundColor Yellow
try {
    # Try to ping Redis using docker
    $result = docker exec bookhihi-redis redis-cli -a bookhihi_redis_password ping 2>$null
    if ($result -eq "PONG") {
        Write-Host "  Redis is connected and responding!" -ForegroundColor Green
    } else {
        Write-Host "  Redis ping failed." -ForegroundColor Red
    }
} catch {
    Write-Host "  Could not connect to Redis. Make sure it's running via Docker." -ForegroundColor Red
}

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "Testing Complete!" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Next Steps:" -ForegroundColor Yellow
Write-Host "1. Start individual services to see them register in Eureka" -ForegroundColor White
Write-Host "2. Access Eureka Dashboard at http://localhost:8761" -ForegroundColor White
Write-Host "3. Test API endpoints through the gateway at http://localhost:8888/api/v1/*" -ForegroundColor White




