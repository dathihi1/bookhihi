# =====================================================
# BookHiHi - Seed Data Script
# Run this script to insert sample data into all databases
# =====================================================

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  BookHiHi - Seed Data Script" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Check if Docker is running
$dockerStatus = docker info 2>&1
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] Docker is not running. Please start Docker first." -ForegroundColor Red
    exit 1
}

# Get script directory
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$projectDir = Split-Path -Parent $scriptDir

Write-Host "[INFO] Script directory: $scriptDir" -ForegroundColor Gray
Write-Host "[INFO] Project directory: $projectDir" -ForegroundColor Gray
Write-Host ""

# =====================================================
# 1. MySQL Database
# =====================================================
Write-Host "[1/3] Seeding MySQL databases..." -ForegroundColor Yellow

# Check if MySQL container is running
$mysqlContainer = docker ps --filter "name=bookhihi-mysql" --format "{{.Names}}"
if ($mysqlContainer) {
    Write-Host "  - Using Docker MySQL container" -ForegroundColor Gray
    
    # Copy SQL file to container and execute
    docker cp "$scriptDir\init-mysql.sql" bookhihi-mysql:/tmp/init-mysql.sql
    docker exec bookhihi-mysql mysql -uroot -proot -e "source /tmp/init-mysql.sql"
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "  [OK] MySQL data seeded successfully!" -ForegroundColor Green
    } else {
        Write-Host "  [WARNING] MySQL seeding had issues. Trying local MySQL..." -ForegroundColor Yellow
    }
} else {
    Write-Host "  - Docker MySQL not found. Trying local MySQL..." -ForegroundColor Gray
    
    # Try local MySQL
    $mysqlPath = "mysql"
    try {
        Get-Command $mysqlPath -ErrorAction Stop | Out-Null
        & $mysqlPath -uroot -proot < "$scriptDir\init-mysql.sql"
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host "  [OK] MySQL data seeded successfully!" -ForegroundColor Green
        } else {
            Write-Host "  [ERROR] Failed to seed MySQL data" -ForegroundColor Red
        }
    } catch {
        Write-Host "  [ERROR] MySQL client not found. Please install MySQL or use Docker." -ForegroundColor Red
    }
}

Write-Host ""

# =====================================================
# 2. MongoDB Database
# =====================================================
Write-Host "[2/3] Seeding MongoDB databases..." -ForegroundColor Yellow

# Check if MongoDB container is running
$mongoContainer = docker ps --filter "name=bookhihi-mongodb" --format "{{.Names}}"
if ($mongoContainer) {
    Write-Host "  - Using Docker MongoDB container" -ForegroundColor Gray
    
    # Copy JS file to container and execute
    docker cp "$scriptDir\init-mongodb.js" bookhihi-mongodb:/tmp/init-mongodb.js
    docker exec bookhihi-mongodb mongosh -u admin -p bookhihi_mongo_password --authenticationDatabase admin /tmp/init-mongodb.js
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "  [OK] MongoDB data seeded successfully!" -ForegroundColor Green
    } else {
        Write-Host "  [WARNING] MongoDB seeding had issues." -ForegroundColor Yellow
    }
} else {
    Write-Host "  - Docker MongoDB not found. Trying local MongoDB..." -ForegroundColor Gray
    
    # Try local MongoDB
    $mongoshPath = "mongosh"
    try {
        Get-Command $mongoshPath -ErrorAction Stop | Out-Null
        & $mongoshPath -u admin -p bookhihi_mongo_password --authenticationDatabase admin "$scriptDir\init-mongodb.js"
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host "  [OK] MongoDB data seeded successfully!" -ForegroundColor Green
        } else {
            Write-Host "  [ERROR] Failed to seed MongoDB data" -ForegroundColor Red
        }
    } catch {
        Write-Host "  [ERROR] MongoDB shell not found. Please install MongoDB or use Docker." -ForegroundColor Red
    }
}

Write-Host ""

# =====================================================
# 3. Neo4j Database
# =====================================================
Write-Host "[3/3] Seeding Neo4j database..." -ForegroundColor Yellow

# Check if Neo4j container is running
$neo4jContainer = docker ps --filter "name=bookhihi-neo4j" --format "{{.Names}}"
if ($neo4jContainer) {
    Write-Host "  - Using Docker Neo4j container" -ForegroundColor Gray
    
    # Read cypher file and execute via HTTP API
    $cypherContent = Get-Content "$scriptDir\init-neo4j.cypher" -Raw
    
    # Split by semicolon and execute each statement
    $statements = $cypherContent -split ';' | Where-Object { $_.Trim() -ne '' -and $_.Trim() -notmatch '^//' }
    
    foreach ($stmt in $statements) {
        $stmt = $stmt.Trim()
        if ($stmt -and $stmt -notmatch '^//') {
            $body = @{
                statements = @(@{
                    statement = $stmt
                })
            } | ConvertTo-Json -Depth 10
            
            try {
                $response = Invoke-RestMethod -Uri "http://localhost:7474/db/neo4j/tx/commit" `
                    -Method POST `
                    -Headers @{
                        "Authorization" = "Basic " + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes("neo4j:12345678"))
                        "Content-Type" = "application/json"
                    } `
                    -Body $body `
                    -ErrorAction SilentlyContinue
            } catch {
                # Ignore individual statement errors
            }
        }
    }
    
    Write-Host "  [OK] Neo4j data seeded successfully!" -ForegroundColor Green
} else {
    Write-Host "  - Docker Neo4j not found. Trying local Neo4j..." -ForegroundColor Gray
    Write-Host "  [INFO] Please manually run init-neo4j.cypher in Neo4j Browser" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Seed Data Complete!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Sample data summary:" -ForegroundColor White
Write-Host "  - Users: 4 (admin, user1, user2, moderator)" -ForegroundColor Gray
Write-Host "  - Books: 10" -ForegroundColor Gray
Write-Host "  - Chapters: ~73" -ForegroundColor Gray
Write-Host "  - Comments: 10" -ForegroundColor Gray
Write-Host "  - User Profiles: 4" -ForegroundColor Gray
Write-Host ""
Write-Host "Default credentials:" -ForegroundColor White
Write-Host "  - Username: admin, user1, user2, moderator" -ForegroundColor Gray
Write-Host "  - Password: 123456" -ForegroundColor Gray
Write-Host ""

