package com.sportbet.casino.baccarat.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class BaccaratRoadmapVO {

    private Long tableId;
    private List<String> bigRoad;
    private List<String> recentResults;
    private int bankerWins;
    private int playerWins;
    private int ties;
    private int bankerPairs;
    private int playerPairs;
}
