package com.sportbet.auth.service.impl;

import com.sportbet.auth.properties.AuthProperties;
import com.sportbet.auth.service.TokenService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

@Service
public class TokenServiceImpl implements TokenService {

    private static final String TOKEN_KEY_PREFIX = "auth:token:";
    private static final String ACTIVE_KEY_PREFIX = "auth:user:active:";
    private static final String BLACKLIST_KEY_PREFIX = "auth:blacklist:";

    private final StringRedisTemplate stringRedisTemplate;
    private final AuthProperties authProperties;

    public TokenServiceImpl(StringRedisTemplate stringRedisTemplate, AuthProperties authProperties) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.authProperties = authProperties;
    }

    @Override
    public void saveSession(Long userId, String accessToken, long expireSeconds) {
        String digest = digest(accessToken);
        String tokenKey = TOKEN_KEY_PREFIX + digest;
        stringRedisTemplate.opsForValue().set(tokenKey, String.valueOf(userId), expireSeconds, TimeUnit.SECONDS);

        if (!authProperties.isMultiLogin()) {
            String activeKey = ACTIVE_KEY_PREFIX + userId;
            String oldDigest = stringRedisTemplate.opsForValue().get(activeKey);
            if (oldDigest != null && !oldDigest.equals(digest)) {
                stringRedisTemplate.delete(TOKEN_KEY_PREFIX + oldDigest);
            }
            stringRedisTemplate.opsForValue().set(activeKey, digest, expireSeconds, TimeUnit.SECONDS);
        }
    }

    @Override
    public boolean validateSession(Long userId, String accessToken) {
        String digest = digest(accessToken);
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(BLACKLIST_KEY_PREFIX + digest))) {
            return false;
        }

        String tokenKey = TOKEN_KEY_PREFIX + digest;
        String storedUserId = stringRedisTemplate.opsForValue().get(tokenKey);
        if (storedUserId == null || !storedUserId.equals(String.valueOf(userId))) {
            return false;
        }

        if (!authProperties.isMultiLogin()) {
            String activeDigest = stringRedisTemplate.opsForValue().get(ACTIVE_KEY_PREFIX + userId);
            return digest.equals(activeDigest);
        }
        return true;
    }

    @Override
    public void invalidateSession(Long userId, String accessToken) {
        String digest = digest(accessToken);
        stringRedisTemplate.delete(TOKEN_KEY_PREFIX + digest);
        if (!authProperties.isMultiLogin()) {
            String activeKey = ACTIVE_KEY_PREFIX + userId;
            String activeDigest = stringRedisTemplate.opsForValue().get(activeKey);
            if (digest.equals(activeDigest)) {
                stringRedisTemplate.delete(activeKey);
            }
        }
    }

    @Override
    public void blacklistToken(String accessToken, long expireSeconds) {
        if (expireSeconds <= 0) {
            expireSeconds = 60;
        }
        stringRedisTemplate.opsForValue().set(
                BLACKLIST_KEY_PREFIX + digest(accessToken), "1", expireSeconds, TimeUnit.SECONDS);
    }

    private String digest(String token) {
        return DigestUtils.md5DigestAsHex(token.getBytes(StandardCharsets.UTF_8));
    }
}
