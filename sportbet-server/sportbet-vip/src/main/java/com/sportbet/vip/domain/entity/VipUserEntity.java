package com.sportbet.vip.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("vip_user")
public class VipUserEntity {
    @TableId
    private Long id;
    private Long userId;
    private String username;
    private String levelCode;
    private Integer levelRank;
    private Long totalGrowth;
    private LocalDateTime lastLevelUpTime;
    private Integer claimBlocked;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
