package com.sportbet.report.support;

import java.util.Map;

public final class ReportLabels {

    private static final Map<String, String> PRODUCT = Map.of(
            "SPORTS", "体育",
            "LOTTERY", "彩票",
            "LIVE", "真人",
            "SLOT", "电子",
            "CHESS", "棋牌",
            "FISHING", "捕鱼"
    );

    private static final Map<String, String> PLATFORM = Map.of(
            "EVOLUTION", "Evolution",
            "PRAGMATIC", "Pragmatic Play",
            "PG", "PG",
            "JDB", "JDB",
            "CQ9", "CQ9",
            "AG", "AG",
            "BBIN", "BBIN"
    );

    private static final Map<String, String> CATEGORY = Map.of(
            "LIVE", "真人",
            "SLOT", "电子",
            "CHESS", "棋牌",
            "FISHING", "捕鱼",
            "LOTTERY", "彩票"
    );

    private static final Map<String, String> ORDER_STATUS = Map.of(
            "PENDING", "待结算",
            "SETTLED", "已结算",
            "CANCELLED", "已取消"
    );

    private ReportLabels() {
    }

    public static String productType(String code) {
        return PRODUCT.getOrDefault(code, code);
    }

    public static String platform(String code) {
        return PLATFORM.getOrDefault(code, code);
    }

    public static String category(String code) {
        return CATEGORY.getOrDefault(code, code);
    }

    public static String orderStatus(String code) {
        return ORDER_STATUS.getOrDefault(code, code);
    }
}
