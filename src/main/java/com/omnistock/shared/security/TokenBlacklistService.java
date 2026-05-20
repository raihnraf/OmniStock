package com.omnistock.shared.security;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class TokenBlacklistService {

    private static final String TOKEN_VERSION_PREFIX = "token_version:";
    private static final String BLACKLIST_PREFIX = "blacklist:";

    private final RedisTemplate<String, Object> redisTemplate;

    public TokenBlacklistService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public Integer getTokenVersion(String email) {
        Object value = redisTemplate.opsForValue().get(TOKEN_VERSION_PREFIX + email);
        return value != null ? (Integer) value : 0;
    }

    public Long incrementTokenVersion(String email) {
        return redisTemplate.opsForValue().increment(TOKEN_VERSION_PREFIX + email);
    }

    public void blacklistRefreshToken(String jti, Duration ttl) {
        redisTemplate.opsForValue().set(BLACKLIST_PREFIX + jti, "1", ttl);
    }

    public boolean isTokenBlacklisted(String jti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + jti));
    }
}
