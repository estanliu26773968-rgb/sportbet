package com.sportbet.rbac.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class RoleVO {
    private Long id;
    private String roleCode;
    private String roleName;
    private String roleType;
    private Integer status;
    private String statusLabel;
    private Integer sortOrder;
    private String remark;
    private List<Long> permissionIds;
    private LocalDateTime createTime;
}
