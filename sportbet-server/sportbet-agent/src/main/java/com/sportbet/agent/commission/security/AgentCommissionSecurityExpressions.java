package com.sportbet.agent.commission.security;

public final class AgentCommissionSecurityExpressions {

    public static final String READ =
            "hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('AUDITOR') or hasRole('FINANCE')";

    public static final String WRITE =
            "hasRole('ADMIN') or hasRole('OPERATOR')";

    public static final String ISSUE =
            "hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('FINANCE')";

    public static final String ADMIN_ONLY = "hasRole('ADMIN')";

    private AgentCommissionSecurityExpressions() {
    }
}
