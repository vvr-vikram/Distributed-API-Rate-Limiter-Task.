-- KEYS[1]: rate limit key (e.g., rate_limit:user:arjun)
-- ARGV[1]: current timestamp in milliseconds
-- ARGV[2]: window size in milliseconds
-- ARGV[3]: limit quota (maximum requests)

local key = KEYS[1]
local now = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
local limit = tonumber(ARGV[3])

local clear_before = now - window

-- Remove old request timestamps outside the current window
redis.call('ZREMRANGEBYSCORE', key, 0, clear_before)

-- Count requests within the current window
local current_requests = redis.call('ZCARD', key)

if current_requests < limit then
    -- Add the current request timestamp
    redis.call('ZADD', key, now, now)
    
    -- Set TTL on the key to prevent memory leaks (e.g., 2 times the window size in seconds)
    local ttl_seconds = math.ceil((window / 1000) * 2)
    redis.call('EXPIRE', key, ttl_seconds)
    
    -- Return allowed (1) and remaining quota
    return {1, limit - current_requests - 1}
else
    -- Return blocked (0) and 0 remaining quota
    return {0, 0}
end
