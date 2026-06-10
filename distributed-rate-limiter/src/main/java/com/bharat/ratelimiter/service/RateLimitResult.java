package com.bharat.ratelimiter.service;

public class RateLimitResult {
    private boolean allowed;
    private int limitQuota;
    private long remaining;
    private long windowSeconds;
    private long resetTimeEpochSecond;

    public RateLimitResult() {}

    public RateLimitResult(boolean allowed, int limitQuota, long remaining, long windowSeconds, long resetTimeEpochSecond) {
        this.allowed = allowed;
        this.limitQuota = limitQuota;
        this.remaining = remaining;
        this.windowSeconds = windowSeconds;
        this.resetTimeEpochSecond = resetTimeEpochSecond;
    }

    public boolean isAllowed() {
        return allowed;
    }

    public void setAllowed(boolean allowed) {
        this.allowed = allowed;
    }

    public int getLimitQuota() {
        return limitQuota;
    }

    public void setLimitQuota(int limitQuota) {
        this.limitQuota = limitQuota;
    }

    public long getRemaining() {
        return remaining;
    }

    public void setRemaining(long remaining) {
        this.remaining = remaining;
    }

    public long getWindowSeconds() {
        return windowSeconds;
    }

    public void setWindowSeconds(long windowSeconds) {
        this.windowSeconds = windowSeconds;
    }

    public long getResetTimeEpochSecond() {
        return resetTimeEpochSecond;
    }

    public void setResetTimeEpochSecond(long resetTimeEpochSecond) {
        this.resetTimeEpochSecond = resetTimeEpochSecond;
    }

    // Static builder method
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private boolean allowed;
        private int limitQuota;
        private long remaining;
        private long windowSeconds;
        private long resetTimeEpochSecond;

        public Builder allowed(boolean allowed) {
            this.allowed = allowed;
            return this;
        }

        public Builder limitQuota(int limitQuota) {
            this.limitQuota = limitQuota;
            return this;
        }

        public Builder remaining(long remaining) {
            this.remaining = remaining;
            return this;
        }

        public Builder windowSeconds(long windowSeconds) {
            this.windowSeconds = windowSeconds;
            return this;
        }

        public Builder resetTimeEpochSecond(long resetTimeEpochSecond) {
            this.resetTimeEpochSecond = resetTimeEpochSecond;
            return this;
        }

        public RateLimitResult build() {
            return new RateLimitResult(allowed, limitQuota, remaining, windowSeconds, resetTimeEpochSecond);
        }
    }
}
