# BookHiHi Integration Test Script
# Tests the entire system through API Gateway

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  BookHiHi - Integration Tests" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

$baseUrl = "http://localhost:8888/api/v1"
$passed = 0
$failed = 0

function Test-Endpoint {
    param($Name, $Url, $Method = "GET", $ExpectedStatus = 200)
    
    try {
        $response = Invoke-WebRequest -Uri $Url -Method $Method -UseBasicParsing -ErrorAction Stop
        if ($response.StatusCode -eq $ExpectedStatus) {
            Write-Host "[PASS] $Name" -ForegroundColor Green
            $script:passed++
            return $true
        } else {
            Write-Host "[FAIL] $Name - Expected $ExpectedStatus, got $($response.StatusCode)" -ForegroundColor Red
            $script:failed++
            return $false
        }
    } catch {
        Write-Host "[FAIL] $Name - $($_.Exception.Message)" -ForegroundColor Red
        $script:failed++
        return $false
    }
}

# Test Infrastructure
Write-Host "`n--- Infrastructure ---" -ForegroundColor Yellow
Test-Endpoint "Eureka Server" "http://localhost:8761/actuator/health"
Test-Endpoint "API Gateway Health" "http://localhost:8888/actuator/health"

# Test Book Service
Write-Host "`n--- Book Service ---" -ForegroundColor Yellow
Test-Endpoint "Get All Books" "$baseUrl/book/books"
Test-Endpoint "Get Featured Books" "$baseUrl/book/books/featured"
Test-Endpoint "Get Book Ranking" "$baseUrl/book/books/ranking"
Test-Endpoint "Get Genres" "$baseUrl/book/books/genres"
Test-Endpoint "Get Book by ID" "$baseUrl/book/books/1"

# Test Chapter Service
Write-Host "`n--- Chapter Service ---" -ForegroundColor Yellow
Test-Endpoint "Get Chapters for Book 1" "$baseUrl/chapter/chapters/book/1"

# Test Comment Service
Write-Host "`n--- Comment Service ---" -ForegroundColor Yellow
Test-Endpoint "Get Comments for Book 1" "$baseUrl/comment/comments/book/1"

# Test Identity Service
Write-Host "`n--- Identity Service ---" -ForegroundColor Yellow
Test-Endpoint "Identity Health" "$baseUrl/identity/actuator/health"

# Summary
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  Test Results" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Passed: $passed" -ForegroundColor Green
Write-Host "  Failed: $failed" -ForegroundColor Red
Write-Host "  Total:  $($passed + $failed)" -ForegroundColor White
Write-Host ""

if ($failed -eq 0) {
    Write-Host "All tests passed!" -ForegroundColor Green
} else {
    Write-Host "Some tests failed. Make sure all services are running." -ForegroundColor Yellow
}

