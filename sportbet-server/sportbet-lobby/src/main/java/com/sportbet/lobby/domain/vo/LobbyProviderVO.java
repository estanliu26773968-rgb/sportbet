package com.sportbet.lobby.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LobbyProviderVO {

    private String categoryCode;
    private String code;
    private String name;
    private String logoUrl;
    private String status;
    private String statusLabel;
    private Integer onlineCount;
    private Integer gameCount;
    private Integer liveMatchCount;
    private Integer todayIssueCount;
    private String hotLabel;
    private String routePath;
}
