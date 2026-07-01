package com.sportbet.rbac.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user_role")
public class SysUserRoleEntity {
    @TableId
    private Long id;
    private Long userId;
    private Long roleId;
    private Integer isPrimary;
    private LocalDateTime createTime;
}
