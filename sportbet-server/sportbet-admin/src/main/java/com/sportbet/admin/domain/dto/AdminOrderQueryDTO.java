package com.sportbet.admin.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminOrderQueryDTO extends AdminPageQueryDTO {

    private String orderNo;
    private Long userId;
    private Integer status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
}
