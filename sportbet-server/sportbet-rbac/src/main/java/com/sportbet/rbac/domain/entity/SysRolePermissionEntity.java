package com.sportbet.rbac.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_role_permission")
public class SysRolePermissionEntity {
    @TableId
    private Long id;
    private Long roleId;
    private Long permissionId;
    private LocalDateTime createTime;
}
