package com.sportbet.operation.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AccountChangeQueryDTO extends OperationPageQueryDTO {

    private String startTime;
    private String endTime;
    private String username;
    private Long userId;
    private String orderNo;
    private String changeType;
    private String changeStatus;
}
