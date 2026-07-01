package com.sportbet.admin.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AdminActivityUpdateDTO {

    @NotNull(message = "活动ID不能为空")
    private Long activityId;

    private String description;

    private String rulesJson;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private BigDecimal budget;

    private Integer status;
}
