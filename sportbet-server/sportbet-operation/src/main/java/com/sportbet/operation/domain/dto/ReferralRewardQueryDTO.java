package com.sportbet.operation.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ReferralRewardQueryDTO extends OperationPageQueryDTO {

    private String statMonth;
    private String username;
    private Long userId;
    private String status;
}
