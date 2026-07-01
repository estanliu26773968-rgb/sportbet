package com.sportbet.admin.domain.vo;

import com.sportbet.sportsbook.domain.vo.MatchSchedulerStatusVO;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminOddsPushStatusVO {

    private int activeConnections;
    private boolean simulatorEnabled;
    private MatchSchedulerStatusVO schedulerStatus;
}
