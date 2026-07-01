package com.sportbet.gateway.support;

import org.slf4j.MDC;

import java.util.UUID;

public final class TraceIdContext {

    public static final String HEADER = "X-Trace-Id";
    public static final String MDC_KEY = "traceId";

    private TraceIdContext() {
    }

    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static void set(String traceId) {
        MDC.put(MDC_KEY, traceId);
    }

    public static String get() {
        return MDC.get(MDC_KEY);
    }

    public static void clear() {
        MDC.remove(MDC_KEY);
    }
}
