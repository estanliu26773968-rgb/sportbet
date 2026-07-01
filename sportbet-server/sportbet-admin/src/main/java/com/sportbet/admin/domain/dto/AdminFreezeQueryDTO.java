package com.sportbet.admin.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminFreezeQueryDTO extends AdminPageQueryDTO {

    private Long userId;
    private String bizType;
    private String bizOrderNo;
    private Integer status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
