package com.sportbet.admin.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminActivityQueryDTO extends AdminPageQueryDTO {

    private String activityType;
    private Long userId;
    private Long activityId;
}
