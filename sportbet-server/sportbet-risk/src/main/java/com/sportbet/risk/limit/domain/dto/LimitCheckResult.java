package com.sportbet.risk.limit.domain.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LimitCheckResult {
    private boolean allowed;
    private String rejectCode;
    private String message;

    public static LimitCheckResult allow() {
        return LimitCheckResult.builder().allowed(true).build();
    }

    public static LimitCheckResult reject(String rejectCode, String message) {
        return LimitCheckResult.builder()
                .allowed(false)
                .rejectCode(rejectCode)
                .message(message)
                .build();
    }
}
