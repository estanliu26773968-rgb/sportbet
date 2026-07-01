package com.sportbet.auth.service;

import com.sportbet.auth.properties.AuthProperties;
import com.sportbet.auth.service.impl.TokenServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TokenServiceTest {

    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        AuthProperties authProperties = new AuthProperties();
        authProperties.setMultiLogin(true);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        tokenService = new TokenServiceImpl(stringRedisTemplate, authProperties);
    }

    @Test
    void validateSession_success() {
        String token = "valid-token";
        when(stringRedisTemplate.hasKey(anyString())).thenReturn(false);
        when(valueOperations.get(anyString())).thenReturn("1001");

        assertTrue(tokenService.validateSession(1001L, token));
    }

    @Test
    void validateSession_expired() {
        when(stringRedisTemplate.hasKey(anyString())).thenReturn(false);
        when(valueOperations.get(anyString())).thenReturn(null);

        assertFalse(tokenService.validateSession(1001L, "expired-token"));
    }

    @Test
    void validateSession_blacklisted() {
        when(stringRedisTemplate.hasKey(anyString())).thenReturn(true);

        assertFalse(tokenService.validateSession(1001L, "blacklisted-token"));
    }

    @Test
    void saveSession_storesToken() {
        tokenService.saveSession(1001L, "access-token", 900L);

        verify(valueOperations).set(anyString(), eq("1001"), eq(900L), eq(TimeUnit.SECONDS));
    }

    @Test
    void invalidateSession_deletesToken() {
        tokenService.invalidateSession(1001L, "access-token");

        verify(stringRedisTemplate).delete(anyString());
    }
}
