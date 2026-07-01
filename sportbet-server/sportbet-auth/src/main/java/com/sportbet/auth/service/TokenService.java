package com.sportbet.auth.service;

public interface TokenService {

    void saveSession(Long userId, String accessToken, long expireSeconds);

    boolean validateSession(Long userId, String accessToken);

    void invalidateSession(Long userId, String accessToken);

    void blacklistToken(String accessToken, long expireSeconds);
}
