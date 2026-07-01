package com.sportbet.operation.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class RewardIssueQueryDTO extends OperationPageQueryDTO {

    private String username;
    private Long userId;
    private String rewardType;
    private String status;
    private String startTime;
    private String endTime;
}
