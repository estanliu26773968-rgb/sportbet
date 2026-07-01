package com.sportbet.rbac.domain.vo;

import lombok.Data;

import java.util.List;

@Data
public class UserRoleVO {
    private Long userId;
    private String username;
    private String primaryRoleCode;
    private List<RoleVO> roles;
}
