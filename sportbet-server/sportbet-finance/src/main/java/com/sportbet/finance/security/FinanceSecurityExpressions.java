package com.sportbet.finance.security;

public final class FinanceSecurityExpressions {

    public static final String READ =
            "hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('AUDITOR') or hasRole('FINANCE')";

    public static final String AUDIT =
            "hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('FINANCE')";

    public static final String PAYOUT =
            "hasRole('ADMIN') or hasRole('FINANCE')";

    public static final String ADJUST_APPLY =
            "hasRole('ADMIN') or hasRole('OPERATOR')";

    public static final String ADJUST_APPROVE =
            "hasRole('ADMIN') or hasRole('FINANCE')";

    public static final String RISK =
            "hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('FINANCE')";

    private FinanceSecurityExpressions() {
    }
}
