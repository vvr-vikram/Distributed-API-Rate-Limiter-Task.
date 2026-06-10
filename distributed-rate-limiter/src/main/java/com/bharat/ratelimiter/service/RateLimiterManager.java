package com.bharat.ratelimiter.service;

import com.bharat.ratelimiter.model.RateLimitRule;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class RateLimiterManager {

    private static final Logger log = LoggerFactory.getLogger(RateLimiterManager.class);

    @Autowired
    private RateLimiter redisRateLimiter;

    @Autowired
    private RateLimiter inMemoryRateLimiter;

    @Autowired
    private RateLimitConfigService configService;

    private final Counter totalRequestsCounter;
    private final Counter rejectedRequestsCounter;
    private final Counter fallbackRequestsCounter;

    @Autowired
    public RateLimiterManager(MeterRegistry meterRegistry) {
        this.totalRequestsCounter = Counter.builder("rate_limiter.requests.total")
                .description("Total requests processed by the rate limiter")
                .register(meterRegistry);
        this.rejectedRequestsCounter = Counter.builder("rate_limiter.requests.rejected")
                .description("Total requests rejected due to rate limits")
                .register(meterRegistry);
        this.fallbackRequestsCounter = Counter.builder("rate_limiter.fallback.active")
                .description("Total requests rate limited using the in-memory fallback")
                .register(meterRegistry);
    }

    /**
     * Resolves the rule and checks the rate limit for a client key.
     * If Redis fails, falls back gracefully to in-memory rate limiting.
     *
     * @param type         the rule type (USER, API_KEY, ENDPOINT)
     * @param identifier   the identifier value (e.g. "arjun", "KEY_DEVI_123", "/api/products")
     * @param defaultLimit default limit if no rule matches in DB
     * @param defaultWindowSeconds default window size if no rule matches in DB
     * @return the evaluation result
     */
    public RateLimitResult checkRateLimit(String type, String identifier, int defaultLimit, long defaultWindowSeconds) {
        totalRequestsCounter.increment();

        // Construct rate limiter key
        String redisKey = String.format("rate_limit:%s:%s", type.toLowerCase(), identifier);
        String configKey = identifier; // Rules in MySQL are stored by the identifier (e.g., username, API key, endpoint path)

        // Retrieve rule config from cache/MySQL
        Optional<RateLimitRule> ruleOpt = configService.getRuleByKey(configKey);
        int limitQuota = defaultLimit;
        long windowSeconds = defaultWindowSeconds;

        if (ruleOpt.isPresent()) {
            RateLimitRule rule = ruleOpt.get();
            limitQuota = rule.getLimitQuota();
            windowSeconds = rule.getWindowSeconds();
            log.debug("Matching rule found for key {}: {} reqs/{}s", identifier, limitQuota, windowSeconds);
        } else {
            log.debug("No custom rule found for key {}. Using default: {} reqs/{}s", identifier, limitQuota, windowSeconds);
        }

        RateLimitResult result;
        try {
            // Attempt to check limit in Redis
            result = redisRateLimiter.checkLimit(redisKey, limitQuota, windowSeconds);
        } catch (Exception e) {
            // Graceful fallback to in-memory sliding window when Redis is unavailable
            fallbackRequestsCounter.increment();
            log.warn("Redis is unavailable. Falling back to InMemoryFallbackRateLimiter for key: {}. Error: {}", redisKey, e.getMessage());
            result = inMemoryRateLimiter.checkLimit(redisKey, limitQuota, windowSeconds);
        }

        if (!result.isAllowed()) {
            rejectedRequestsCounter.increment();
            log.warn("Rate limit exceeded for key: {}. Quota: {}/{}s", redisKey, limitQuota, windowSeconds);
        }

        return result;
    }
}
