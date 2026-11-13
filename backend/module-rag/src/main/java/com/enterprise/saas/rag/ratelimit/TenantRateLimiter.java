package com.enterprise.saas.rag.ratelimit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TenantRateLimiter {

    private final StringRedisTemplate redisTemplate;

    private static final int DEFAULT_MAX_QUERIES_PER_MINUTE = 60;

    /**
     * Checks if tenant has remaining query capacity within the current minute window.
     * Uses atomic Redis INCR with 60s sliding/fixed window TTL.
     */
    public boolean allowQuery(UUID tenantId) {
        return allowQuery(tenantId, DEFAULT_MAX_QUERIES_PER_MINUTE);
    }

    public boolean allowQuery(UUID tenantId, int maxPerMinute) {
        String key = "ratelimit:rag:" + tenantId;
        try {
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, Duration.ofSeconds(60));
            }
            if (count != null && count > maxPerMinute) {
                log.warn("Rate limit exceeded for tenantId: {} (current: {}, max: {})", tenantId, count, maxPerMinute);
                return false;
            }
            return true;
        } catch (Exception e) {
            log.warn("Redis rate limiter unavailable, falling back to allow: {}", e.getMessage());
            return true; // Graceful degradation if Redis is temporarily unreachable
        }
    }
}

