# Bharat Distributed API Rate Limiter

A high-performance, production-grade **Distributed API Rate Limiter** built with **Spring Boot 3**, **Redis**, and **MySQL**. The system protects API endpoints from abuse by restricting requests within a sliding window. It utilizes atomic Redis Lua scripting to avoid race conditions across multiple application instances and features a robust local fallback mechanism that automatically takes over if Redis becomes unavailable.

---

## 🇮🇳 Indian Context & Symbols Used
To reflect the local heritage and context, all sample configurations and data use Indian names and symbols:
*   **API Keys / Client Identifiers**: 
    *   `KEY_ADMIN_999` (Administrative access to modify configurations).
    *   `KEY_ARJUN_123` (Premium client tier).
    *   `KEY_PRIYA_456` (Standard client tier).
*   **Sample Endpoint Data**: GET `/api/products` retrieves premium local products including *Amul Pure Ghee*, *Darjeeling Tea*, *Kanchipuram Silk Saree*, *Alphonso Mangoes*, and *Kashmiri Saffron*.
*   **Sample Order Processing**: POST `/api/orders` simulates logistics mapping using Indian carrier networks like *Delhivery Express* and *India Post Speed Post*.

---

## 🏗️ System Architecture & Logic

```mermaid
flowchart TD
    Client[Client Request] --> Interceptor[RateLimiterInterceptor]
    Interceptor --> Security[Security Context / Whitelist Check]
    
    subgraph Rate Limiting Engine
        Security --> Manager[RateLimiterManager]
        Manager --> Rules[Retrieve Rule from Cache/MySQL]
        Manager --> RedisCheck{Is Redis Available?}
        
        RedisCheck -- Yes --> RedisLimiter[RedisRateLimiter - Run Lua Script]
        RedisCheck -- No/Connection Fail --> FallbackLimiter[InMemoryFallbackRateLimiter]
    end
    
    RedisLimiter --> Evaluation{Is Allowed?}
    FallbackLimiter --> Evaluation
    
    Evaluation -- Yes --> Controller[Route to Controller]
    Evaluation -- No --> Throw429[Throw RateLimitExceededException - HTTP 429]
```

### 1. Sliding Window Log Algorithm (Redis Lua Script)
Unlike Fixed Window Rate limiting, which suffers from traffic bursts at window boundaries, the **Sliding Window Log** tracks exact request timestamps.
1. Each request adds a millisecond timestamp to a Redis Sorted Set (`ZSET`).
2. An atomic Lua script executes:
    *   Removes timestamps older than the sliding window start: `ZREMRANGEBYSCORE key 0 (now - windowMs)`.
    *   Counts remaining elements: `ZCARD key`.
    *   If within limits, adds the current timestamp: `ZADD key now now`.
    *   Sets key expiration to prevent memory leaks.
3. Lua scripts run single-threaded inside Redis, ensuring absolute atomicity and eliminating race conditions in distributed environments.

### 2. High-Performance Configuration Caching
Rate limit rules are persisted in **MySQL** (enabling persistent admin changes), but are synchronized in an in-memory cache (`ConcurrentHashMap`) in the application. This ensures that verifying a rate limit does not result in a database query, preserving sub-millisecond response latency.

### 3. Graceful Fallback
If the Redis cluster experiences downtime or network splits, the `RateLimiterManager` intercepts the exception, logs a warning, and redirects requests to `InMemoryFallbackRateLimiter`. This fallback uses a local `ConcurrentSkipListSet` to enforce sliding window rate limiting on the local node until Redis recovers.

---

## ⚙️ Tech Stack & Requirements
*   **Java**: 17+
*   **Framework**: Spring Boot 3.1.5 (Spring Web, Spring Security, Spring Data JPA, Spring Data Redis, Actuator)
*   **Database**: MySQL 8.x
*   **Central Storage**: Redis (e.g. running on localhost:6379)
*   **IDE**: Eclipse / STS
*   **Documentation**: Swagger-UI / OpenAPI 3

---

## 📂 Project Structure
```
distributed-rate-limiter/
├── pom.xml                                # Maven dependencies
├── README.md                              # Project documentation
└── src/
    └── main/
        ├── java/
        │   └── com/bharat/ratelimiter/
        │       ├── RateLimiterApplication.java # Main application & Swagger configuration
        │       ├── config/
        │       │   ├── ApiKeyAuthFilter.java   # Custom API Key security extraction filter
        │       │   ├── RedisConfig.java        # Redis template & Lua script loader
        │       │   ├── SecurityConfig.java     # Security filters & endpoint policies
        │       │   └── WebMvcConfig.java       # Interceptor registration
        │       ├── controller/
        │       │   ├── OrderController.java    # Protected endpoint: POST /api/orders
        │       │   ├── ProductController.java  # Protected endpoint: GET /api/products
        │       │   └── RateLimitConfigController.java # Admin endpoint: /rate-limit/config
        │       ├── exception/
        │       │   ├── ErrorResponse.java      # Custom error response payload
        │       │   ├── GlobalExceptionHandler.java # Maps exceptions to HTTP codes & headers
        │       │   └── RateLimitExceededException.java # Thrown on limit breaches
        │       ├── interceptor/
        │       │   └── RateLimiterInterceptor.java # Intercepts requests, validates IPs & rules
        │       ├── model/
        │       │   └── RateLimitRule.java      # JPA entity for rate limiting configurations
        │       ├── repository/
        │       │   └── RateLimitRuleRepository.java # JPA repository for MySQL operations
        │       └── service/
        │           ├── InMemoryFallbackRateLimiter.java # Local sliding window log
        │           ├── RateLimitConfigService.java # Manages rules and cache
        │           ├── RateLimitResult.java    # Result payload holder
        │           ├── RateLimiter.java        # Unified Rate Limiter interface
        │           ├── RateLimiterManager.java # Orchestrator & fallback router
        │           └── RedisRateLimiter.java   # Redis Lua sliding window log handler
        └── resources/
            ├── application.properties          # Server, database, and Redis properties
            └── scripts/
                └── sliding_window_log.lua      # Atomic Redis script
```

---

## 📮 Postman Collection
An importable Postman Collection v2.1 file is available in the root of the project:
*   [distributed_rate_limiter_postman_collection.json](file:///c:/Users/vikra.VIGNESHXBS-HP/eclipse-workspace/distributed-rate-limiter/distributed_rate_limiter_postman_collection.json)

To import it:
1. Open Postman.
2. Click **Import**.
3. Select the `distributed_rate_limiter_postman_collection.json` file from the project folder.
4. Set the collection variable `base_url` (default is `http://localhost:8080`) if your application port is different.
5. Set the collection variable `rule_id` when testing the PUT and DELETE admin configuration calls.

---

## 🚀 Running the Application

### 1. Database Setup
Ensure MySQL is running on `localhost:3306`. The application properties are configured with:
*   **Database**: `bharat_rate_limiter` (Will be automatically created if it doesn't exist due to `createDatabaseIfNotExist=true`)
*   **Username**: `root`
*   **Password**: `1254`

### 2. Import into Eclipse
1. Open Eclipse.
2. Select **File -> Import... -> Maven -> Existing Maven Projects**.
3. Browse to the `distributed-rate-limiter` folder.
4. Click **Finish**. Eclipse will resolve all dependencies using Maven.

### 3. Run the Application
You can run it directly from Eclipse by right-clicking `RateLimiterApplication.java` -> **Run As -> Java Application**, or via command line:
```bash
mvn spring-boot:run
```

Once started, the application will listen on port `8080`.

---

## 🔌 API Reference & Usage

All requests to `/api/**` and `/rate-limit/**` require a header named `X-API-KEY`.

### 1. Sample Protected Resource API
#### GET `/api/products`
Retrieves the list of Indian products.
*   **Header**: `X-API-KEY: KEY_ARJUN_123` (Premium tier - limit is 1000 requests/minute)
*   **Header**: `X-API-KEY: KEY_PRIYA_456` (Standard tier - limit is 100 requests/minute by default)

**Successful Response Headers (HTTP 200 OK):**
```http
HTTP/1.1 200 OK
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 99
X-RateLimit-Reset: 1780829864
Content-Type: application/json
```

**Blocked Response (HTTP 429 Too Many Requests):**
```json
{
  "timestamp": "2026-06-08T10:00:00.123",
  "status": 429,
  "error": "Too Many Requests",
  "message": "Primary client rate limit exceeded. Reset time (Epoch Seconds): 1780829864",
  "path": "/api/products"
}
```

---

### 2. Order Processing API (Strict limit)
#### POST `/api/orders`
Submits a mock order.
*   **Header**: `X-API-KEY: KEY_ARJUN_123`
*   **Payload**:
```json
{
  "productName": "Kanchipuram Silk Saree",
  "quantity": 2,
  "customerName": "Arjun Sharma",
  "deliveryCity": "Bengaluru"
}
```

---

### 3. Admin Rate Limit Configuration API (MySQL Storage)
Only requests containing an administrative API key (e.g. `X-API-KEY: KEY_ADMIN_999`) are authorized to access configuration APIs.

#### A. Fetch Current Rules
*   **GET** `http://localhost:8080/rate-limit/config`

#### B. Create New Custom Rule
*   **POST** `http://localhost:8080/rate-limit/config`
*   **Payload**:
```json
{
  "ruleType": "API_KEY",
  "ruleKey": "KEY_PRIYA_456",
  "limitQuota": 5,
  "windowSeconds": 60,
  "description": "Restrict Priya to 5 requests per minute"
}
```
*(This will immediately save to MySQL and update the in-memory lookup cache, instantly enforcing the limit on subsequent API requests).*

#### C. Update Existing Rule
*   **PUT** `http://localhost:8080/rate-limit/config/{id}`
*   **Payload**:
```json
{
  "ruleType": "API_KEY",
  "ruleKey": "KEY_PRIYA_456",
  "limitQuota": 10,
  "windowSeconds": 60,
  "description": "Increase limit to 10 requests per minute"
}
```

#### D. Delete Rule
*   **DELETE** `http://localhost:8080/rate-limit/config/{id}`

#### E. Force Cache Reload
*   **POST** `http://localhost:8080/rate-limit/config/reload`

---

## 📊 Monitoring & Actuator Metrics
Spring Boot Actuator tracks custom metrics registered by the `RateLimiterManager`.
*   **Health Status**: `http://localhost:8080/actuator/health`
*   **Metrics List**: `http://localhost:8080/actuator/metrics`
*   **Total Checked Requests**: `http://localhost:8080/actuator/metrics/rate_limiter.requests.total`
*   **Total Rejected Requests**: `http://localhost:8080/actuator/metrics/rate_limiter.requests.rejected`
*   **Active Fallbacks (Redis Down)**: `http://localhost:8080/actuator/metrics/rate_limiter.fallback.active`

---

## 🛠️ Testing Fallback Logic
1. Run the application with Redis running. Make rapid calls. You will notice that Redis key values increment and standard headers return.
2. Stop the local Redis server (or change the port in `application.properties` to a wrong port like `6380` and restart the application).
3. Call GET `/api/products` using an API Key.
4. You will see warning logs in the Spring console:
   `WARN  c.b.r.s.RateLimiterManager - Redis is unavailable. Falling back to InMemoryFallbackRateLimiter for key: rate_limit:apikey:KEY_PRIYA_456`
5. The application will continue to work perfectly! The rate limiting headers will still be calculated accurately, and HTTP 429 will be returned if the limit is breached, proving the robustness of the fallback system.
