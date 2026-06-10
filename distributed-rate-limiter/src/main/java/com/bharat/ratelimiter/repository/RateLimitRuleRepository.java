package com.bharat.ratelimiter.repository;

import com.bharat.ratelimiter.model.RateLimitRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RateLimitRuleRepository extends JpaRepository<RateLimitRule, Long> {
    
    /**
     * Find a rate limiting rule by its key.
     *
     * @param ruleKey the key of the rule (e.g. "arjun", "/api/products")
     * @return the optional rate limit rule
     */
    Optional<RateLimitRule> findByRuleKey(String ruleKey);
}
