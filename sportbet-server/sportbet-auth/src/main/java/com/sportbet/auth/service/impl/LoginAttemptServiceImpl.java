package com.sportbet.auth.service.impl;

import com.sportbet.auth.properties.AuthProperties;
import com.sportbet.auth.service.LoginAttemptService;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class LoginAttemptServiceImpl implements LoginAttemptService {

    private static final String FAIL_KEY_PREFIX = "auth:login:fail:";
    private static final String LOCK_KEY_PREFIX = "auth:login:lock:";

    private final StringRedisTemplate stringRedisTemplate;
    private final AuthProperties authProperties;

    public LoginAttemptServiceImpl(StringRedisTemplate stringRedisTemplate, AuthProperties authProperties) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.authProperties = authProperties;
    }

    @Override
    public void checkLocked(String account) {
        if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(LOCK_KEY_PREFIX + account))) {
            throw new BizException(ResultCodeEnum.ACCOUNT_LOCKED);
        }
    }

    @Override
    public void onLoginFail(String account) {
        String failKey = FAIL_KEY_PREFIX + account;
        Long count = stringRedisTemplate.opsForValue().increment(failKey);
        if (count != null && count == 1L) {
            stringRedisTemplate.expire(failKey, authProperties.getLockMinutes(), TimeUnit.MINUTES);
        }
        if (count != null && count >= authProperties.getMaxLoginFailures()) {
            stringRedisTemplate.opsForValue().set(
                    LOCK_KEY_PREFIX + account, "1", authProperties.getLockMinutes(), TimeUnit.MINUTES);
            stringRedisTemplate.delete(failKey);
        }
    }

    @Override
    public void onLoginSuccess(String account) {
        stringRedisTemplate.delete(FAIL_KEY_PREFIX + account);
        stringRedisTemplate.delete(LOCK_KEY_PREFIX + account);
    }
}
