package com.sportbet.operation.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ThirdGameBetQueryDTO extends OperationPageQueryDTO {

    private String username;
    private Long userId;
    private String orderNo;
    private String gamePlatform;
    private String startTime;
    private String endTime;
    private String orderStatus;
}
