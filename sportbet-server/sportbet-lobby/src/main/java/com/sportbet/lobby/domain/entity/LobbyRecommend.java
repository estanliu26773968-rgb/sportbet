package com.sportbet.lobby.domain.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("lobby_recommend")
public class LobbyRecommend {

    @TableId
    private Long id;
    private String recommendType;
    private String refCode;
    private String title;
    private String subtitle;
    private String imageUrl;
    private String routePath;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
