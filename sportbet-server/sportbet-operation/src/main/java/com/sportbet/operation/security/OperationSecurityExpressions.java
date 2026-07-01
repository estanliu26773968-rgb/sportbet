package com.sportbet.operation.security;

/**
 * 运营后台权限：
 * - 运营专员 OPERATOR：查询 + 审核
 * - 运营主管 ADMIN：全部写操作
 * - 财务 FINANCE：奖励发放
 * - 审计 AUDITOR：只读
 */
public final class OperationSecurityExpressions {

    public static final String READ =
            "hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('AUDITOR') or hasRole('FINANCE')";

    public static final String WRITE =
            "hasRole('ADMIN') or hasRole('OPERATOR')";

    public static final String REWARD_ISSUE =
            "hasRole('ADMIN') or hasRole('OPERATOR') or hasRole('FINANCE')";

    public static final String ADMIN_ONLY = "hasRole('ADMIN')";

    private OperationSecurityExpressions() {
    }
}
