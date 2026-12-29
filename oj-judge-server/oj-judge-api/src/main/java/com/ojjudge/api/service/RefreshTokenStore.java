package com.ojjudge.api.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Redis 中的 refresh token 存储。只保存 SHA-256 哈希，键为 {@code oj:rt:{sha256hex}}。
 *
 * @author jacobzp
 */
@Service
public class RefreshTokenStore {

    private static final String KEY_PREFIX = "oj:rt:";

    private final StringRedisTemplate redisTemplate;
    private final long refreshTtlSeconds;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenStore(
            StringRedisTemplate redisTemplate,
            @Value("${jwt.refresh-ttl-seconds:604800}") long refreshTtlSeconds) {
        this.redisTemplate = redisTemplate;
        this.refreshTtlSeconds = refreshTtlSeconds;
    }

    /** 生成 32 字节 URL-safe refresh token 明文。 */
    public String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public void save(String refreshToken, long userId) {
        redisTemplate
                .opsForValue()
                .set(
                        key(refreshToken),
                        String.valueOf(userId),
                        Duration.ofSeconds(refreshTtlSeconds));
    }

    public Long findUserId(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return null;
        }
        String value = redisTemplate.opsForValue().get(key(refreshToken));
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public void delete(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        redisTemplate.delete(key(refreshToken));
    }

    String key(String refreshToken) {
        return KEY_PREFIX + sha256Hex(refreshToken);
    }

    static String sha256Hex(String refreshToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(refreshToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}
