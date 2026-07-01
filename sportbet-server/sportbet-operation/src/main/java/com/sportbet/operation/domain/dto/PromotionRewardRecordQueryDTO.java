package com.sportbet.operation.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class PromotionRewardRecordQueryDTO extends OperationPageQueryDTO {

    private String username;
    private Long userId;
    private Long activityId;
    private Long configId;
    private String levelName;
    private String status;
    private String startTime;
    private String endTime;
}
