package com.sportbet.user.domain.enums;

import lombok.Getter;

@Getter
public enum UserRole {

    USER("USER", "普通用户"),
    AGENT_LEVEL_1("AGENT_LEVEL_1", "一级代理"),
    AGENT_LEVEL_2("AGENT_LEVEL_2", "二级代理"),
    OPERATOR("OPERATOR", "运营人员"),
    ADMIN("ADMIN", "系统管理员");

    private final String code;
    private final String desc;

    UserRole(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
