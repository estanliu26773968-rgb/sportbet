package utils;

import config.TestConfig;

public final class IdempotentKeys {

    private IdempotentKeys() {
    }

    public static String forCase(String caseId, String template) {
        if (template != null && !template.isBlank() && !template.contains("{ts}")) {
            return template.trim();
        }
        String base = (template == null || template.isBlank()) ? caseId : template.replace("{ts}", String.valueOf(System.currentTimeMillis()));
        return base + "-" + System.nanoTime();
    }

    public static String stableForCase(String caseId) {
        return caseId + "-IDEM-STABLE";
    }
}
