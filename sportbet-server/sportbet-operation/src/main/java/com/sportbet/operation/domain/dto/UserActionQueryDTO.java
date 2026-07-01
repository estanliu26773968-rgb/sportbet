package com.sportbet.operation.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserActionQueryDTO extends OperationPageQueryDTO {

    private String startTime;
    private String endTime;
    private String username;
    private Long userId;
    private String actionType;
    private String ip;
}
