package com.bharat.ratelimiter.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service("redisRateLimiter")
public class RedisRateLimiter implements RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RedisRateLimiter.class);

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private RedisScript<List> rateLimitScript;

    @Override
    @SuppressWarnings("unchecked")
    public RateLimitResult checkLimit(String key, int limitQuota, long windowSeconds) {
        long now = System.currentTimeMillis();
        long windowMs = windowSeconds * 1000;
        
        try {
            // Execute the Lua script atomically in Redis
            // KEYS[1]: key
            // ARGV[1]: now (ms)
            // ARGV[2]: windowMs (ms)
            // ARGV[3]: limitQuota
            List<Long> result = (List<Long>) redisTemplate.execute(
                    rateLimitScript,
                    Collections.singletonList(key),
                    String.valueOf(now),
                    String.valueOf(windowMs),
                    String.valueOf(limitQuota)
            );

            if (result != null && result.size() >= 2) {
                boolean allowed = result.get(0) == 1;
                long remaining = result.get(1);
                long resetTime = (now + windowMs) / 1000; // Reset time is when the current window expires
                
                return RateLimitResult.builder()
                        .allowed(allowed)
                        .limitQuota(limitQuota)
                        .remaining(remaining)
                        .windowSeconds(windowSeconds)
                        .resetTimeEpochSecond(resetTime)
                        .build();
            }
        } catch (Exception e) {
            // Log Redis execution exception; the manager will catch this and apply fallback logic
            log.error("Failed to execute rate limit Lua script in Redis for key: {}. Error: {}", key, e.getMessage());
            throw e;
        }

        // Return a default allowed result if execution failed or returned null (fail-open internally)
        return RateLimitResult.builder()
                .allowed(true)
                .limitQuota(limitQuota)
                .remaining(limitQuota)
                .windowSeconds(windowSeconds)
                .resetTimeEpochSecond((now + windowMs) / 1000)
                .build();
    }
}
