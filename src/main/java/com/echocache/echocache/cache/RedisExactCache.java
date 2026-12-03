package com.echocache.echocache.cache;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Optional;

@Component
public class RedisExactCache implements ExactCache {

    private final StringRedisTemplate redis;
    private final Duration ttl;

    public RedisExactCache(StringRedisTemplate redis, @Value("${echocache.ttl-seconds:86400}") long ttlSeconds) {
        this.redis = redis;
        this.ttl = Duration.ofSeconds(ttlSeconds);
    }

    @Override
    public Optional<String> get(String normalizedPrompt) {
        try {
            return Optional.ofNullable(redis.opsForValue().get(key(normalizedPrompt)));
        } catch (Exception e) {            // Redis down must not take the API down
            return Optional.empty();
        }
    }

    @Override
    public void put(String normalizedPrompt, String answer) {
        try {
            redis.opsForValue().set(key(normalizedPrompt), answer, ttl);
        } catch (Exception ignored) {}
    }

    private static String key(String s) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
            return "echo:exact:" + HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
