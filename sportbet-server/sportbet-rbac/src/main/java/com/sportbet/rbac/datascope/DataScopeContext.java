package com.sportbet.rbac.datascope;

import lombok.Data;

public final class DataScopeContext {

    private static final ThreadLocal<ScopeParam> HOLDER = new ThreadLocal<>();

    private DataScopeContext() {
    }

    public static void set(ScopeParam param) {
        HOLDER.set(param);
    }

    public static ScopeParam get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    @Data
    public static class ScopeParam {
        private boolean enabled = true;
        private boolean skip;
        private Long userId;
        private String scopeType;
        private String scopeValue;
        private String userAlias = "";
        private String agentAlias = "";
        private String resourceType;
    }
}
