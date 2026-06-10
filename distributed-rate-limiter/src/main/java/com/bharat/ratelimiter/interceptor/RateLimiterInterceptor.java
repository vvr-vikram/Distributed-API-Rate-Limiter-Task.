package com.bharat.ratelimiter.interceptor;

import com.bharat.ratelimiter.exception.RateLimitExceededException;
import com.bharat.ratelimiter.service.RateLimitResult;
import com.bharat.ratelimiter.service.RateLimiterManager;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Component
public class RateLimiterInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RateLimiterInterceptor.class);

    @Autowired
    private RateLimiterManager rateLimiterManager;

    private final Set<String> whitelistIps = new HashSet<>();

    @Value("${app.rate-limiter.whitelist-ips:127.0.0.1,0:0:0:0:0:0:0:1}")
    public void setWhitelistIps(String whitelistProp) {
        if (whitelistProp != null && !whitelistProp.trim().isEmpty()) {
            Arrays.stream(whitelistProp.split(","))
                    .map(String::trim)
                    .forEach(whitelistIps::add);
        }
        log.info("Loaded IP Whitelist: {}", whitelistIps);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String clientIp = request.getRemoteAddr();
        
        // 1. IP Whitelist Check (Bypass rate limiting for internal services)
        if (whitelistIps.contains(clientIp)) {
            log.debug("Bypassing rate limiter for whitelisted IP: {}", clientIp);
            return true;
        }

        // 2. Resolve Primary Identity (API Key -> User -> Client IP)
        String primaryType = "USER";
        String primaryIdentifier = clientIp;
        
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) {
            String principalName = auth.getName();
            if (principalName.startsWith("KEY_")) {
                primaryType = "APIKEY";
                primaryIdentifier = principalName;
            } else {
                primaryType = "USER";
                primaryIdentifier = principalName;
            }
        }

        // Default Limits: 100 requests per 60 seconds
        int defaultLimit = 100;
        long defaultWindowSeconds = 60;
        
        // Premium limits are higher (1000 requests per 60 seconds)
        if (auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_PREMIUM"))) {
            defaultLimit = 1000;
        }

        // 3. Perform Primary Check (Client Rate Limiting)
        RateLimitResult primaryResult = rateLimiterManager.checkRateLimit(
                primaryType,
                primaryIdentifier,
                defaultLimit,
                defaultWindowSeconds
        );

        // Bind response headers from primary check
        setRateLimitHeaders(response, primaryResult);

        if (!primaryResult.isAllowed()) {
            throw new RateLimitExceededException(
                    "Primary client rate limit exceeded.",
                    primaryResult.getLimitQuota(),
                    primaryResult.getRemaining(),
                    primaryResult.getResetTimeEpochSecond()
            );
        }

        // 4. Perform Secondary Check (Endpoint Rate Limiting)
        String requestURI = request.getRequestURI();
        
        // Skip endpoint checking for config APIs, swagger, actuator
        if (!requestURI.startsWith("/rate-limit/") && !requestURI.startsWith("/swagger") && !requestURI.startsWith("/v3/api-docs") && !requestURI.startsWith("/actuator")) {
            // Default endpoint limit: 100 requests per 60 seconds (but can be overridden in MySQL)
            RateLimitResult endpointResult = rateLimiterManager.checkRateLimit(
                    "ENDPOINT",
                    requestURI,
                    200, // liberal default for endpoints, easily overridden in MySQL config
                    60
            );

            if (!endpointResult.isAllowed()) {
                // If endpoint limit is exceeded, update headers to reflect the blocked endpoint limit
                setRateLimitHeaders(response, endpointResult);
                throw new RateLimitExceededException(
                        "Rate limit exceeded for endpoint: " + requestURI,
                        endpointResult.getLimitQuota(),
                        endpointResult.getRemaining(),
                        endpointResult.getResetTimeEpochSecond()
                );
            }
        }

        return true;
    }

    private void setRateLimitHeaders(HttpServletResponse response, RateLimitResult result) {
        response.setHeader("X-RateLimit-Limit", String.valueOf(result.getLimitQuota()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.getRemaining()));
        response.setHeader("X-RateLimit-Reset", String.valueOf(result.getResetTimeEpochSecond()));
    }
}
