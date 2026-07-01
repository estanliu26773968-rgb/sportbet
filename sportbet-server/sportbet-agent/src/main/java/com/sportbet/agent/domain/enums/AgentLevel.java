package com.sportbet.agent.domain.enums;

import lombok.Getter;

@Getter
public enum AgentLevel {

    MASTER(0, "MASTER", "总代"),
    AGENT_L1(1, "AGENT_LEVEL_1", "一级代理"),
    AGENT_L2(2, "AGENT_LEVEL_2", "二级代理"),
    MEMBER(3, "USER", "普通会员");

    private final int code;
    private final String name;
    private final String desc;

    AgentLevel(int code, String name, String desc) {
        this.code = code;
        this.name = name;
        this.desc = desc;
    }

    public static AgentLevel fromCode(int code) {
        for (AgentLevel level : values()) {
            if (level.code == code) {
                return level;
            }
        }
        return MEMBER;
    }

    public static AgentLevel fromName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("不支持的代理层级: " + name);
        }
        String normalized = name.trim().toUpperCase();
        if ("AGENT_L1".equals(normalized)) {
            return AGENT_L1;
        }
        if ("AGENT_L2".equals(normalized)) {
            return AGENT_L2;
        }
        for (AgentLevel level : values()) {
            if (level.name.equalsIgnoreCase(normalized)) {
                return level;
            }
        }
        throw new IllegalArgumentException("不支持的代理层级: " + name);
    }

    /** 与 {@link com.sportbet.user.domain.enums.UserRole} / Spring Security 角色对齐 */
    public String toSecurityRole() {
        return switch (this) {
            case AGENT_L1 -> "AGENT_LEVEL_1";
            case AGENT_L2 -> "AGENT_LEVEL_2";
            default -> "USER";
        };
    }
}
