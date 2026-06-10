package com.bharat.ratelimiter.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles RateLimitExceededException and returns HTTP 429 (Too Many Requests).
     * Binds rate limiting headers to the response.
     */
    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleRateLimitExceeded(
            RateLimitExceededException ex, HttpServletRequest request, HttpServletResponse response) {
        
        // Log the blocked request for monitoring/analysis
        log.warn("Rate limit breached at path: {} by client. Limit: {}, Remaining: {}, Reset: {}",
                request.getRequestURI(), ex.getLimitQuota(), ex.getRemaining(), ex.getResetTimeEpochSecond());

        // Re-enforce headers in the response in case they weren't caught in interceptor
        response.setHeader("X-RateLimit-Limit", String.valueOf(ex.getLimitQuota()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(ex.getRemaining()));
        response.setHeader("X-RateLimit-Reset", String.valueOf(ex.getResetTimeEpochSecond()));

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.TOO_MANY_REQUESTS.value())
                .error(HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase())
                .message(ex.getMessage() + " Reset time (Epoch Seconds): " + ex.getResetTimeEpochSecond())
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(errorResponse);
    }

    /**
     * Fallback exception handler for all other unhandled exceptions (HTTP 500).
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception occurred: ", ex);

        ErrorResponse errorResponse = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }
}
