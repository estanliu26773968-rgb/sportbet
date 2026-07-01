package com.sportbet.rbac.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_permission")
public class SysPermissionEntity {
    @TableId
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
    private LocalDateTime updateTime;
}
