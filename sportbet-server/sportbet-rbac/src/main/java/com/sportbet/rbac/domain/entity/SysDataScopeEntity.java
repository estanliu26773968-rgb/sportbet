package com.sportbet.rbac.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_data_scope")
public class SysDataScopeEntity {
    @TableId
    private Long id;
    private Long roleId;
    private String resourceType;
    private String scopeType;
    private String scopeValue;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
