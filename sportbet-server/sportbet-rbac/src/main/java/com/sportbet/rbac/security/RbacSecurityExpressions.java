package com.sportbet.rbac.security;

public final class RbacSecurityExpressions {

    private RbacSecurityExpressions() {
    }

    public static final String MANAGE = "@ss.hasPerm('system:role:edit')";
    public static final String VIEW = "@ss.hasPerm('system:role:view') or @ss.hasPerm('system:permission:view')";
    public static final String DATA_SCOPE = "@ss.hasPerm('system:datascope:edit')";
    public static final String USER_ASSIGN = "@ss.hasPerm('system:user:edit')";
}
