package com.sirius.DevMate.config.security.jwt.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OAuthLoginExchange {
    private static final String PREFIX = "oauth:exchange:";
    private static final Duration TTL = Duration.ofSeconds(45);
    private final StringRedisTemplate redis;

    public String issue(String accessToken) {
        String code = UUID.randomUUID().toString();
        redis.opsForValue().set(PREFIX + code, accessToken, TTL);
        return code;
    }

    public String redeem(UUID code) {
        return redis.opsForValue().getAndDelete(PREFIX + code);
    }
}
