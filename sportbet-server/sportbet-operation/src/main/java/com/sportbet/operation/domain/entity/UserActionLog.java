package com.sportbet.operation.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_action_log")
public class UserActionLog {

    @TableId
    private Long id;
    private Long userId;
    private String username;
    private String actionType;
    private String actionDetail;
    private String ip;
    private String device;
    private String userAgent;
    private LocalDateTime createdAt;
}
