package com.sportbet.casino.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("casino_game_session")
public class CasinoSession {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String sessionNo;

    private Long userId;

    private Long tableId;

    private Long providerId;

    private Integer status;

    private String enterToken;

    private String providerSessionId;

    private String clientIp;

    private String deviceInfo;

    private LocalDateTime startedAt;

    private LocalDateTime endedAt;

    private LocalDateTime expiredAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
