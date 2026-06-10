package com.bharat.ratelimiter.exception;

public class RateLimitExceededException extends RuntimeException {

    private final int limitQuota;
    private final long remaining;
    private final long resetTimeEpochSecond;

    public RateLimitExceededException(String message, int limitQuota, long remaining, long resetTimeEpochSecond) {
        super(message);
        this.limitQuota = limitQuota;
        this.remaining = remaining;
        this.resetTimeEpochSecond = resetTimeEpochSecond;
    }

    public int getLimitQuota() {
        return limitQuota;
    }

    public long getRemaining() {
        return remaining;
    }

    public long getResetTimeEpochSecond() {
        return resetTimeEpochSecond;
    }
}
