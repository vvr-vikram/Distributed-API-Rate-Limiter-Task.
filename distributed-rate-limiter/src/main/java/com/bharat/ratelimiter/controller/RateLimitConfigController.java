package com.bharat.ratelimiter.controller;

import com.bharat.ratelimiter.model.RateLimitRule;
import com.bharat.ratelimiter.service.RateLimitConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/rate-limit/config")
@Tag(name = "Rate Limit Configuration API", description = "Admin-only endpoints for dynamically updating rate limit rules")
@SecurityRequirement(name = "ApiKey")
public class RateLimitConfigController {

    @Autowired
    private RateLimitConfigService configService;

    @GetMapping
    @Operation(summary = "Get all rate limit rules", description = "Fetches all rate limit configuration rules stored in the database.")
    public ResponseEntity<List<RateLimitRule>> getAllRules() {
        return ResponseEntity.ok(configService.getAllRules());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get rate limit rule by ID", description = "Fetches details of a specific rate limit rule.")
    public ResponseEntity<RateLimitRule> getRuleById(@PathVariable Long id) {
        return configService.getRuleById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @Operation(summary = "Create a new rate limit rule", description = "Creates a rate limit rule and syncs it with the in-memory cache.")
    public ResponseEntity<RateLimitRule> createRule(@Valid @RequestBody RateLimitRule rule) {
        RateLimitRule created = configService.createRule(rule);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing rate limit rule", description = "Modifies an existing rate limit rule and updates the cache.")
    public ResponseEntity<RateLimitRule> updateRule(@PathVariable Long id, @Valid @RequestBody RateLimitRule ruleDetails) {
        return configService.updateRule(id, ruleDetails)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a rate limit rule", description = "Deletes a rule by ID and removes it from the cache.")
    public ResponseEntity<Void> deleteRule(@PathVariable Long id) {
        boolean deleted = configService.deleteRule(id);
        if (deleted) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @PostMapping("/reload")
    @Operation(summary = "Reload configuration cache", description = "Forces the in-memory cache to sync and reload all rules directly from MySQL database.")
    public ResponseEntity<String> reloadCache() {
        configService.loadRulesIntoCache();
        return ResponseEntity.ok("Rate limit rules cache successfully reloaded from database.");
    }
}
