package com.sportbet.operation.domain.dto;

import lombok.Data;

@Data
public class PromotionRewardRiskRuleSaveDTO {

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
