package com.sportbet.dashboard.security;

public final class DashboardSecurityExpressions {

    public static final String READ =
            "hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('AUDITOR') or hasRole('FINANCE')";

    public static final String BOSS =
            "hasRole('ADMIN')";

    private DashboardSecurityExpressions() {
    }
}
