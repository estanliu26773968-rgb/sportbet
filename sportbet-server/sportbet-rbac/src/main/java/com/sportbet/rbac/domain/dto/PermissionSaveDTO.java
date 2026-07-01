package com.sportbet.rbac.domain.dto;

import lombok.Data;

@Data
public class PermissionSaveDTO {
    private Long id;
    private String permissionCode;
    private String permissionName;
    private String module;
    private String permissionType;
    private Long parentId;
    private String routePath;
    private String icon;
    private Integer sortOrder;
    private Integer status;
}
