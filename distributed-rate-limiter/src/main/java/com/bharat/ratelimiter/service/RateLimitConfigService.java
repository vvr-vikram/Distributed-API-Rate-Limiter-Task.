package com.bharat.ratelimiter.service;

import com.bharat.ratelimiter.model.RateLimitRule;
import com.bharat.ratelimiter.repository.RateLimitRuleRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitConfigService {

    private static final Logger log = LoggerFactory.getLogger(RateLimitConfigService.class);

    @Autowired
    private RateLimitRuleRepository repository;

    // High performance in-memory cache of rules
    private final Map<String, RateLimitRule> rulesCache = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        loadRulesIntoCache();
    }

    /**
     * Loads all rules from MySQL database into the in-memory cache.
     */
    public synchronized void loadRulesIntoCache() {
        log.info("Loading rate limiting rules from MySQL into cache...");
        try {
            List<RateLimitRule> rules = repository.findAll();
            rulesCache.clear();
            for (RateLimitRule rule : rules) {
                rulesCache.put(rule.getRuleKey(), rule);
            }
            log.info("Successfully loaded {} rate limiting rules.", rulesCache.size());
        } catch (Exception e) {
            log.error("Failed to load rate limiting rules from MySQL: {}", e.getMessage());
        }
    }

    public List<RateLimitRule> getAllRules() {
        return repository.findAll();
    }

    public Optional<RateLimitRule> getRuleById(Long id) {
        return repository.findById(id);
    }

    public Optional<RateLimitRule> getRuleByKey(String key) {
        // First look in cache, then fall back to database
        RateLimitRule cachedRule = rulesCache.get(key);
        if (cachedRule != null) {
            return Optional.of(cachedRule);
        }
        
        Optional<RateLimitRule> dbRule = repository.findByRuleKey(key);
        dbRule.ifPresent(rule -> rulesCache.put(key, rule));
        return dbRule;
    }

    public RateLimitRule createRule(RateLimitRule rule) {
        RateLimitRule saved = repository.save(rule);
        rulesCache.put(saved.getRuleKey(), saved);
        log.info("Created new rate limit rule: {} -> {} reqs/{}s", saved.getRuleKey(), saved.getLimitQuota(), saved.getWindowSeconds());
        return saved;
    }

    public Optional<RateLimitRule> updateRule(Long id, RateLimitRule updatedDetails) {
        return repository.findById(id).map(existing -> {
            // Remove old key from cache if changed
            if (!existing.getRuleKey().equals(updatedDetails.getRuleKey())) {
                rulesCache.remove(existing.getRuleKey());
            }
            
            existing.setRuleType(updatedDetails.getRuleType());
            existing.setRuleKey(updatedDetails.getRuleKey());
            existing.setLimitQuota(updatedDetails.getLimitQuota());
            existing.setWindowSeconds(updatedDetails.getWindowSeconds());
            existing.setDescription(updatedDetails.getDescription());
            
            RateLimitRule saved = repository.save(existing);
            rulesCache.put(saved.getRuleKey(), saved);
            log.info("Updated rate limit rule: {} -> {} reqs/{}s", saved.getRuleKey(), saved.getLimitQuota(), saved.getWindowSeconds());
            return saved;
        });
    }

    public boolean deleteRule(Long id) {
        return repository.findById(id).map(rule -> {
            repository.delete(rule);
            rulesCache.remove(rule.getRuleKey());
            log.info("Deleted rate limit rule for key: {}", rule.getRuleKey());
            return true;
        }).orElse(false);
    }
}
