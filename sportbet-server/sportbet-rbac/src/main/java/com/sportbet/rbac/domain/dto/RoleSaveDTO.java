package com.sportbet.rbac.domain.dto;

import lombok.Data;

import java.util.List;

@Data
public class RoleSaveDTO {
    private Long id;
    private String roleCode;
    private String roleName;
    private String roleType;
    private Integer status;
    private Integer sortOrder;
    private String remark;
    private List<Long> permissionIds;
}
