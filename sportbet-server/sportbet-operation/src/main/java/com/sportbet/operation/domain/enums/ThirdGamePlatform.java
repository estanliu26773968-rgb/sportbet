package com.sportbet.operation.domain.enums;

import lombok.Getter;

@Getter
public enum ThirdGamePlatform {

    PP("PP", "PP电子", "SLOT"),
    PG("PG", "PG电子", "SLOT"),
    CQ9("CQ9", "CQ9电子", "SLOT"),
    JDB("JDB", "JDB电子", "SLOT"),
    AG("AG", "AG真人", "LIVE"),
    BBIN("BBIN", "BBIN真人", "LIVE"),
    EVO("EVO", "Evolution真人", "LIVE"),
    DG("DG", "DG真人", "LIVE"),
    WM("WM", "WM真人", "LIVE"),
    FISHING("FISHING", "捕鱼游戏", "FISHING"),
    CHESS("CHESS", "棋牌游戏", "CHESS");

    private final String code;
    private final String label;
    private final String category;

    ThirdGamePlatform(String code, String label, String category) {
        this.code = code;
        this.label = label;
        this.category = category;
    }

    public static String labelOf(String code) {
        if (code == null) {
            return "";
        }
        for (ThirdGamePlatform platform : values()) {
            if (platform.code.equals(code)) {
                return platform.label;
            }
        }
        return code;
    }
}
