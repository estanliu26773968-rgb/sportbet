package com.sportbet.rbac.domain.dto;

import lombok.Data;

import java.util.List;

@Data
public class UserRoleAssignDTO {
    private Long userId;
    private List<Long> roleIds;
    private Long primaryRoleId;
}
