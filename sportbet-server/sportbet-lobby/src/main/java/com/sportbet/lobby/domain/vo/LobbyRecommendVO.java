package com.sportbet.lobby.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LobbyRecommendVO {

    private String type;
    private String refCode;
    private String title;
    private String subtitle;
    private String imageUrl;
    private String routePath;
}
