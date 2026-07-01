package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PromotionRewardRiskRuleVO {

    private Long id;
    private Long activityId;
    private Boolean sameIpEnabled;
    private Integer sameIpThreshold;
    private Boolean sameDeviceEnabled;
    private Integer sameDeviceThreshold;
    private Boolean sameBankEnabled;
    private Integer sameBankThreshold;
    private Boolean sameRealnameEnabled;
    private Integer sameRealnameThreshold;
    private Boolean autoBlockEnabled;
}
