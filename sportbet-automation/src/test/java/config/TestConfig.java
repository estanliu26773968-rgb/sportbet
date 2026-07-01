package config;

import java.math.BigDecimal;

public final class TestConfig {

    public static final String API_BASE_URL = env("sportbet.api.baseUrl", "http://localhost:8080");
    public static final int API_TIMEOUT_SEC = intEnv("sportbet.api.timeoutSec", 30);

    public static final String DB_HOST = env("sportbet.db.host", "localhost");
    public static final int DB_PORT = intEnv("sportbet.db.port", 3308);
    public static final String DB_USER = env("sportbet.db.user", "sportbet");
    public static final String DB_PASSWORD = env("sportbet.db.password", "sportbet123");
    public static final String DB_NAME = env("sportbet.db.database", "sportbet");

    public static final String FILTER_GROUP = env("test.group", "");
    public static final String FILTER_CASE_ID = env("test.caseId", "");
    public static final String FILTER_PRIORITY = env("test.priority", "");

    public static final long DEFAULT_TABLE_ID = longEnv("sportbet.baccarat.tableId", 70001L);
    public static final BigDecimal DEFAULT_WALLET_BALANCE = new BigDecimal(env("sportbet.test.walletBalance", "100000"));
    public static final int SETTLEMENT_TIMEOUT_SEC = intEnv("sportbet.test.settlementTimeoutSec", 90);
    public static final int OUTCOME_RETRY_MAX = intEnv("sportbet.test.outcomeRetryMax", 40);
    public static final int POLL_INTERVAL_MS = intEnv("sportbet.test.pollIntervalMs", 500);

    private TestConfig() {
    }

    public static String jdbcUrl() {
        return "jdbc:mysql://" + DB_HOST + ":" + DB_PORT + "/" + DB_NAME
                + "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true";
    }

    private static String env(String key, String defaultValue) {
        String v = System.getProperty(key);
        if (v == null || v.isBlank()) {
            v = System.getenv(key.replace('.', '_').toUpperCase());
        }
        return (v == null || v.isBlank()) ? defaultValue : v.trim();
    }

    private static int intEnv(String key, int defaultValue) {
        String v = env(key, String.valueOf(defaultValue));
        return Integer.parseInt(v);
    }

    private static long longEnv(String key, long defaultValue) {
        String v = env(key, String.valueOf(defaultValue));
        return Long.parseLong(v);
    }
}
