package com.sportbet.admin.security;

import lombok.Getter;

@Getter
public enum AdminRole {

    ADMIN("ADMIN", "系统管理员"),
    OPERATOR("OPERATOR", "运营专员"),
    AUDITOR("AUDITOR", "审计人员"),
    FINANCE("FINANCE", "财务人员");

    private final String code;
    private final String desc;

    AdminRole(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static boolean isAdminRole(String role) {
        if (role == null) {
            return false;
        }
        for (AdminRole adminRole : values()) {
            if (adminRole.code.equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }
}
