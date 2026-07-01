package com.sportbet.admin.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminUserQueryDTO extends AdminPageQueryDTO {

    private String username;
    private Long userId;
    private String phone;
    private String inviteCode;
    private Integer status;
    private LocalDateTime registerStart;
    private LocalDateTime registerEnd;
}
