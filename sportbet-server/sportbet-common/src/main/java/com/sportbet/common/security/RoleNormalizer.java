package com.sportbet.common.security;

/**
 * 统一 JWT / user_profile 角色编码与历史别名（如 AGENT_L1 → AGENT_LEVEL_1）。
 */
public final class RoleNormalizer {

    private RoleNormalizer() {
    }

    public static String normalize(String role) {
        if (role == null || role.isBlank()) {
            return "USER";
        }
        return switch (role.trim().toUpperCase()) {
            case "AGENT_L1" -> "AGENT_LEVEL_1";
            case "AGENT_L2" -> "AGENT_LEVEL_2";
            default -> role.trim();
        };
    }
}
