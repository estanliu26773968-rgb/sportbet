package com.sportbet.risk.exposure.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class ExposureCheckResult {
    private boolean allowed;
    private String rejectCode;
    private String message;
    private BigDecimal userAvailable;
    private List<LegAvailability> legAvailabilities;

    @Data
    @Builder
    public static class LegAvailability {
        private Long oddsId;
        private BigDecimal available;
        private BigDecimal requested;
    }
}
