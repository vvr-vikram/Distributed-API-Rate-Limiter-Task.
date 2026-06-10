package com.bharat.ratelimiter.service;

public interface RateLimiter {

    /**
     * Checks if a request for the given key is allowed within the rate limit.
     *
     * @param key           the unique rate limit key (e.g. rate_limit:user:arjun)
     * @param limitQuota    the maximum requests allowed in the window
     * @param windowSeconds the window size in seconds
     * @return the result containing allow/deny status and limit metadata
     */
    RateLimitResult checkLimit(String key, int limitQuota, long windowSeconds);
}
