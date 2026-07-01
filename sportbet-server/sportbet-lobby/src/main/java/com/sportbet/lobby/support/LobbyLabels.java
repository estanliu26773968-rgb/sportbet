package com.sportbet.lobby.support;

public final class LobbyLabels {

    private LobbyLabels() {
    }

    public static String providerStatus(String status) {
        if (status == null) {
            return "未知";
        }
        return switch (status) {
            case "OPEN" -> "开放中";
            case "MAINTENANCE" -> "维护中";
            case "CLOSED" -> "已关闭";
            default -> status;
        };
    }
}
