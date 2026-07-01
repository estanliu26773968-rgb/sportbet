package com.sportbet.dashboard.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class DashboardFeedItemVO {
    private String eventType;
    private String eventLabel;
    private Long userId;
    private String username;
    private BigDecimal amount;
    private String detail;
    private LocalDateTime eventTime;
    private Boolean alert;
}
