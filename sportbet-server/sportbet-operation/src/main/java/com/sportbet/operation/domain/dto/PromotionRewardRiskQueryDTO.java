package com.sportbet.operation.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class PromotionRewardRiskQueryDTO extends OperationPageQueryDTO {

    private String username;
    private Long userId;
    private Long activityId;
    private String status;
    private String riskType;
}
