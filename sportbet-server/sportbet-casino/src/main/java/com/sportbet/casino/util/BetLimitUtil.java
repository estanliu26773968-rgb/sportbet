package com.sportbet.casino.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.domain.dto.BetAreaDTO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class BetLimitUtil {

    private BetLimitUtil() {
    }

    public static void validate(List<BetAreaDTO> betAreas, BigDecimal tableMin, BigDecimal tableMax,
                                String betLimitJson, ObjectMapper objectMapper) {
        BigDecimal total = betAreas.stream()
                .map(BetAreaDTO::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(tableMin) < 0 || total.compareTo(tableMax) > 0) {
            throw new IllegalArgumentException("超过桌台限红");
        }
        Map<String, Map<String, BigDecimal>> limits = parseLimits(betLimitJson, objectMapper);
        for (BetAreaDTO area : betAreas) {
            Map<String, BigDecimal> areaLimit = limits.get(area.getArea());
            if (areaLimit == null) {
                continue;
            }
            BigDecimal min = areaLimit.get("min");
            BigDecimal max = areaLimit.get("max");
            if (min != null && area.getAmount().compareTo(min) < 0) {
                throw new IllegalArgumentException("低于区域最小限红");
            }
            if (max != null && area.getAmount().compareTo(max) > 0) {
                throw new IllegalArgumentException("超过区域限红");
            }
        }
    }

    private static Map<String, Map<String, BigDecimal>> parseLimits(String json, ObjectMapper objectMapper) {
        try {
            if (json == null || json.isBlank()) {
                return Map.of();
            }
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return Map.of();
        }
    }
}
