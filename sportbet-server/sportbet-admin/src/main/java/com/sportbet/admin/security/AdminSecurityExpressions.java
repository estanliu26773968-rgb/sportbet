package com.sportbet.admin.security;

public final class AdminSecurityExpressions {

    public static final String READ =
            "hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('AUDITOR') or hasRole('FINANCE')";
    public static final String WRITE =
            "hasRole('ADMIN') or hasRole('OPERATOR')";
    public static final String FINANCE =
            "hasRole('ADMIN') or hasRole('FINANCE')";
    public static final String ADMIN_ONLY = "hasRole('ADMIN')";
    public static final String RISK = "hasRole('ADMIN') or hasRole('OPERATOR')";

    private AdminSecurityExpressions() {
    }

    public static boolean canRead(String role) {
        return AdminRole.ADMIN.getCode().equalsIgnoreCase(role)
                || AdminRole.OPERATOR.getCode().equalsIgnoreCase(role)
                || AdminRole.AUDITOR.getCode().equalsIgnoreCase(role);
    }

    public static boolean canWrite(String role) {
        return AdminRole.ADMIN.getCode().equalsIgnoreCase(role)
                || AdminRole.OPERATOR.getCode().equalsIgnoreCase(role);
    }

    public static void requireRead(String role) {
        if (!canRead(role)) {
            throw new com.sportbet.common.exception.BizException(
                    com.sportbet.common.enums.ResultCodeEnum.FORBIDDEN, "无后台查询权限");
        }
    }

    public static void requireWrite(String role) {
        if (!canWrite(role)) {
            throw new com.sportbet.common.exception.BizException(
                    com.sportbet.common.enums.ResultCodeEnum.FORBIDDEN, "无后台操作权限");
        }
    }
}
