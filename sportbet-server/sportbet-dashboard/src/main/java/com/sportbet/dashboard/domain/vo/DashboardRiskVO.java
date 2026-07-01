package com.sportbet.dashboard.domain.vo;

import lombok.Data;

@Data
public class DashboardRiskVO {
    private Integer riskUserCount;
    private Integer frozenUserCount;
    private Integer abnormalTxCount;
    private Integer largeTxCount;
    private Integer arbitrageCount;
    private Integer scoreSafe;
    private Integer scoreLow;
    private Integer scoreMid;
    private Integer scoreHigh;
}
