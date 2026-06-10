package com.bharat.ratelimiter.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;

@Service("inMemoryRateLimiter")
@EnableScheduling
public class InMemoryFallbackRateLimiter implements RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(InMemoryFallbackRateLimiter.class);

    // Storage for rate limit key -> sorted set of request timestamps (in milliseconds)
    private final Map<String, ConcurrentSkipListSet<Long>> storage = new ConcurrentHashMap<>();

    @Override
    public RateLimitResult checkLimit(String key, int limitQuota, long windowSeconds) {
        long now = System.currentTimeMillis();
        long windowMs = windowSeconds * 1000;
        long clearBefore = now - windowMs;

        // Retrieve or initialize the set of timestamps for this key
        ConcurrentSkipListSet<Long> timestamps = storage.computeIfAbsent(key, k -> new ConcurrentSkipListSet<>());

        synchronized (timestamps) {
            // Remove timestamps that fall outside the sliding window
            timestamps.headSet(clearBefore).clear();

            int currentRequests = timestamps.size();

            if (currentRequests < limitQuota) {
                // Ensure unique timestamp in the set even if hit within the same millisecond
                long uniqueTimestamp = now;
                while (timestamps.contains(uniqueTimestamp)) {
                    uniqueTimestamp++;
                }
                timestamps.add(uniqueTimestamp);

                long remaining = limitQuota - timestamps.size();
                long resetTime = (now + windowMs) / 1000;

                return RateLimitResult.builder()
                        .allowed(true)
                        .limitQuota(limitQuota)
                        .remaining(remaining)
                        .windowSeconds(windowSeconds)
                        .resetTimeEpochSecond(resetTime)
                        .build();
            } else {
                long resetTime = (now + windowMs) / 1000;
                return RateLimitResult.builder()
                        .allowed(false)
                        .limitQuota(limitQuota)
                        .remaining(0)
                        .windowSeconds(windowSeconds)
                        .resetTimeEpochSecond(resetTime)
                        .build();
            }
        }
    }

    /**
     * Periodic task executing every 60 seconds to clean up inactive keys from storage.
     * This prevents memory leaks if clients stop making requests.
     */
    @Scheduled(fixedDelay = 60000)
    public void cleanUpStorage() {
        long now = System.currentTimeMillis();
        // We consider keys inactive if they are empty
        storage.forEach((key, timestamps) -> {
            synchronized (timestamps) {
                // Remove elements older than 1 hour just to clean up
                long clearBefore = now - 3600000;
                timestamps.headSet(clearBefore).clear();
                
                if (timestamps.isEmpty()) {
                    storage.remove(key);
                    log.debug("Cleaned up inactive in-memory rate limit key: {}", key);
                }
            }
        });
    }
}
