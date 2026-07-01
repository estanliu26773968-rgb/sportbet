package com.sportbet.auth.service;

public interface LoginAttemptService {

    void checkLocked(String account);

    void onLoginFail(String account);

    void onLoginSuccess(String account);
}
