package com.sportbet.common.tenant;

/**
 * 多租户上下文，由 GatewayTenantFilter 注入，MyBatis 拦截器自动追加 tenant_id 条件。
 */
public final class TenantContext {

    public static final String HEADER = "X-Tenant-Id";
    public static final long DEFAULT_TENANT_ID = 1L;

    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> LOCALE = new ThreadLocal<>();
    private static final ThreadLocal<String> TIMEZONE = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setTenantId(Long tenantId) {
        TENANT_ID.set(tenantId != null ? tenantId : DEFAULT_TENANT_ID);
    }

    public static long getTenantId() {
        Long id = TENANT_ID.get();
        return id != null ? id : DEFAULT_TENANT_ID;
    }

    public static void setLocale(String locale) {
        LOCALE.set(locale);
    }

    public static String getLocale() {
        String locale = LOCALE.get();
        return locale != null ? locale : "zh_CN";
    }

    public static void setTimezone(String timezone) {
        TIMEZONE.set(timezone);
    }

    public static String getTimezone() {
        String tz = TIMEZONE.get();
        return tz != null ? tz : "Asia/Shanghai";
    }

    public static void clear() {
        TENANT_ID.remove();
        LOCALE.remove();
        TIMEZONE.remove();
    }
}
