# PowerShell Test Script for Bharat Distributed API Rate Limiter
# Ensure the Spring Boot application is running on http://localhost:8080 before executing this script.

$ErrorActionPreference = "Stop"

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "🇮🇳 STARTING DISTRIBUTED API RATE LIMITER TEST SUITE 🇮🇳" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# Define endpoints and keys
$baseUrl = "http://localhost:8080"
$configUrl = "$baseUrl/rate-limit/config"
$productsUrl = "$baseUrl/api/products"
$ordersUrl = "$baseUrl/api/orders"
$metricsUrl = "$baseUrl/actuator/metrics"

$adminKey = "KEY_ADMIN_999"
$priyaKey = "KEY_PRIYA_456"
$arjunKey = "KEY_ARJUN_123"

# Helper function to send requests and display headers
function Send-Request {
    param(
        [string]$Url,
        [string]$Method,
        [string]$ApiKey,
        [object]$Body = $null
    )

    $headers = @{
        "X-API-KEY" = $ApiKey
    }

    if ($Body) {
        $headers.Add("Content-Type", "application/json")
        $bodyJson = $Body | ConvertTo-Json
    } else {
        $bodyJson = $null
    }

    try {
        $response = Invoke-WebRequest -Uri $Url -Method $Method -Headers $headers -Body $bodyJson -UseBasicParsing -ErrorAction Stop
        
        $limit = $response.Headers["X-RateLimit-Limit"]
        $remaining = $response.Headers["X-RateLimit-Remaining"]
        $reset = $response.Headers["X-RateLimit-Reset"]
        
        Write-Host "Status: $($response.StatusCode) | Limit: $limit | Remaining: $remaining | Reset: $reset" -ForegroundColor Green
    }
    catch {
        $ex = $_.Exception
        if ($ex.Response) {
            $statusCode = [int]$ex.Response.StatusCode
            $limit = $ex.Response.Headers["X-RateLimit-Limit"]
            $remaining = $ex.Response.Headers["X-RateLimit-Remaining"]
            $reset = $ex.Response.Headers["X-RateLimit-Reset"]
            
            Write-Host "Status: $statusCode | Limit: $limit | Remaining: $remaining | Reset: $reset (BLOCKED)" -ForegroundColor Red
        } else {
            Write-Host "Connection error: $($ex.Message)" -ForegroundColor Red
        }
    }
}

# Step 0: Clean up any existing rule for Priya to make tests repeatable and idempotent
Write-Host "`n0. Cleaning up existing rule for Priya if present..." -ForegroundColor Yellow
$headers = @{ "X-API-KEY" = $adminKey }
try {
    $existingRules = Invoke-RestMethod -Uri $configUrl -Method Get -Headers $headers
    foreach ($rule in $existingRules) {
        if ($rule.ruleKey -eq $priyaKey) {
            Write-Host "Found existing rule for Priya (ID=$($rule.id)). Deleting it first..." -ForegroundColor Cyan
            $deleteUrl = "$configUrl/$($rule.id)"
            $null = Invoke-WebRequest -Uri $deleteUrl -Method Delete -Headers $headers
            Write-Host "Deleted existing rule." -ForegroundColor Green
        }
    }
} catch {
    Write-Host "Cleanup check skipped or failed: $_" -ForegroundColor DarkYellow
}

# Step 1: Create a Rate Limiting Rule for Priya using Admin Key
Write-Host "`n1. Creating rate limiting rule for standard user Priya ($priyaKey)..." -ForegroundColor Yellow
$rulePayload = @{
    ruleType = "API_KEY"
    ruleKey = $priyaKey
    limitQuota = 5
    windowSeconds = 15
    description = "Priya standard limit of 5 requests per 15 seconds"
}

try {
    $headers = @{ "X-API-KEY" = $adminKey; "Content-Type" = "application/json" }
    $bodyJson = $rulePayload | ConvertTo-Json
    $ruleResponse = Invoke-RestMethod -Uri $configUrl -Method Post -Headers $headers -Body $bodyJson
    Write-Host "Successfully created rule: ID=$($ruleResponse.id), Key=$($ruleResponse.ruleKey), Limit=$($ruleResponse.limitQuota)" -ForegroundColor Green
} catch {
    Write-Host "Error creating rule: $_. Please make sure the app is running and your MySQL/Redis settings are correct." -ForegroundColor Red
    exit
}

# Step 2: Test Rate Limiting for Priya (Limit: 5 requests / 15 seconds)
Write-Host "`n2. Triggering Priya's rate limit. Making 8 rapid requests to GET /api/products..." -ForegroundColor Yellow
for ($i = 1; $i -le 8; $i++) {
    Write-Host -NoNewline "Request #$i -> "
    Send-Request -Url $productsUrl -Method Get -ApiKey $priyaKey
    Start-Sleep -Milliseconds 100
}

Write-Host "`nWaiting 15 seconds for Priya's rate limit window to reset..." -ForegroundColor Yellow
Start-Sleep -Seconds 15

Write-Host "Making one more request after reset window..." -ForegroundColor Yellow
Write-Host -NoNewline "Request #9 -> "
Send-Request -Url $productsUrl -Method Get -ApiKey $priyaKey

# Step 3: Test Rate Limiting for Premium User Arjun (Default: 1000 requests / minute)
Write-Host "`n3. Testing Premium user Arjun ($arjunKey). Limit should be high (default 1000)..." -ForegroundColor Yellow
for ($i = 1; $i -le 3; $i++) {
    Write-Host -NoNewline "Request #$i -> "
    Send-Request -Url $productsUrl -Method Get -ApiKey $arjunKey
}

# Step 4: Test Order Endpoint Strict Rate Limiting Demo
Write-Host "`n4. Testing Order processing API with Arjun's key..." -ForegroundColor Yellow
$orderPayload = @{
    productName = "Kanchipuram Silk Saree"
    quantity = 1
    customerName = "Arjun Sharma"
    deliveryCity = "Bengaluru"
}
Write-Host -NoNewline "Placing order -> "
Send-Request -Url $ordersUrl -Method Post -ApiKey $arjunKey -Body $orderPayload

# Step 5: Check Actuator Metrics
Write-Host "`n5. Fetching Rate Limiter metrics from Spring Actuator..." -ForegroundColor Yellow
try {
    $totalMetric = Invoke-RestMethod -Uri "$metricsUrl/rate_limiter.requests.total"
    $rejectedMetric = Invoke-RestMethod -Uri "$metricsUrl/rate_limiter.requests.rejected"
    
    $totalCount = ($totalMetric.measurements | Where-Object { $_.statistic -eq "COUNT" }).value
    $rejectedCount = ($rejectedMetric.measurements | Where-Object { $_.statistic -eq "COUNT" }).value
    
    Write-Host "Actuator Metrics:" -ForegroundColor Cyan
    Write-Host "  - Total requests processed: $totalCount" -ForegroundColor Cyan
    Write-Host "  - Total requests rejected: $rejectedCount" -ForegroundColor Cyan
} catch {
    Write-Host "Failed to fetch actuator metrics: $_" -ForegroundColor Red
}

Write-Host "`n==========================================================" -ForegroundColor Cyan
Write-Host "🇮🇳 TEST SUITE COMPLETED SUCCESSFULLY 🇮🇳" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan
