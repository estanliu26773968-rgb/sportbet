package com.sportbet.common.cache;

public final class CacheKeyConstants {

    private CacheKeyConstants() {
    }

    public static final String USER_INFO = "user:info:";
    public static final String WALLET_BALANCE = "wallet:balance:";
    public static final String ODDS_MATCH = "odds:match:";
    public static final String RISK_SCORE = "risk:score:";
    public static final String CONFIG_CENTER = "config:center:";
    public static final String RBAC_CONTEXT = "rbac:context:";

    public static final long TTL_USER_SECONDS = 1800;
    public static final long TTL_WALLET_SECONDS = 300;
    public static final long TTL_ODDS_SECONDS = 10;
    public static final long TTL_RISK_SECONDS = 3600;
}
