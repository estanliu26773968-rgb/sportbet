package com.sportbet.rbac.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class PermissionVO {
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
    private LocalDateTime createTime;
    private List<PermissionVO> children;
}
