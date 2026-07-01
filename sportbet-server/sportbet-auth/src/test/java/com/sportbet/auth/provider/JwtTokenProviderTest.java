package com.sportbet.auth.provider;

import com.sportbet.auth.properties.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("sportbet-test-secret-key-256-bits-minimum-length");
        properties.setIssuer("sportbet-test");
        properties.setAccessTokenExpire(900L);
        jwtTokenProvider = new JwtTokenProvider(properties);
    }

    @Test
    void createAccessToken_usesUniqueJti() {
        String token1 = jwtTokenProvider.createAccessToken(1L, "user1", "USER");
        String token2 = jwtTokenProvider.createAccessToken(1L, "user1", "USER");

        assertNotNull(jwtTokenProvider.parseClaims(token1).getId());
        assertNotNull(jwtTokenProvider.parseClaims(token2).getId());
        assertNotEquals(jwtTokenProvider.parseClaims(token1).getId(),
                jwtTokenProvider.parseClaims(token2).getId());
        assertNotEquals(token1, token2);
    }
}
