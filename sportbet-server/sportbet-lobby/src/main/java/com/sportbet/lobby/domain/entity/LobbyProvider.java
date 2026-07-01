package com.sportbet.lobby.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("lobby_provider")
public class LobbyProvider {

    @TableId
    private Long id;
    private String categoryCode;
    private String code;
    private String name;
    private String logoUrl;
    private String providerStatus;
    private Integer onlineCount;
    private Integer gameCount;
    private Integer liveMatchCount;
    private Integer todayIssueCount;
    private String hotLabel;
    private String routePath;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
