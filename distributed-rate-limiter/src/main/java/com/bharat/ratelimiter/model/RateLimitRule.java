package com.bharat.ratelimiter.model;

import jakarta.persistence.*;

@Entity
@Table(name = "rate_limit_rules")
public class RateLimitRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rule_type", nullable = false)
    private String ruleType; // e.g. "USER", "API_KEY", "ENDPOINT"

    @Column(name = "rule_key", nullable = false, unique = true)
    private String ruleKey; // e.g. "arjun", "KEY_DEVI_123", "/api/orders"

    @Column(name = "limit_quota", nullable = false)
    private Integer limitQuota; // max requests allowed

    @Column(name = "window_seconds", nullable = false)
    private Long windowSeconds; // window size in seconds

    @Column(name = "description")
    private String description;

    public RateLimitRule() {}

    public RateLimitRule(Long id, String ruleType, String ruleKey, Integer limitQuota, Long windowSeconds, String description) {
        this.id = id;
        this.ruleType = ruleType;
        this.ruleKey = ruleKey;
        this.limitQuota = limitQuota;
        this.windowSeconds = windowSeconds;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRuleType() {
        return ruleType;
    }

    public void setRuleType(String ruleType) {
        this.ruleType = ruleType;
    }

    public String getRuleKey() {
        return ruleKey;
    }

    public void setRuleKey(String ruleKey) {
        this.ruleKey = ruleKey;
    }

    public Integer getLimitQuota() {
        return limitQuota;
    }

    public void setLimitQuota(Integer limitQuota) {
        this.limitQuota = limitQuota;
    }

    public Long getWindowSeconds() {
        return windowSeconds;
    }

    public void setWindowSeconds(Long windowSeconds) {
        this.windowSeconds = windowSeconds;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String ruleType;
        private String ruleKey;
        private Integer limitQuota;
        private Long windowSeconds;
        private String description;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder ruleType(String ruleType) {
            this.ruleType = ruleType;
            return this;
        }

        public Builder ruleKey(String ruleKey) {
            this.ruleKey = ruleKey;
            return this;
        }

        public Builder limitQuota(Integer limitQuota) {
            this.limitQuota = limitQuota;
            return this;
        }

        public Builder windowSeconds(Long windowSeconds) {
            this.windowSeconds = windowSeconds;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public RateLimitRule build() {
            return new RateLimitRule(id, ruleType, ruleKey, limitQuota, windowSeconds, description);
        }
    }
}
