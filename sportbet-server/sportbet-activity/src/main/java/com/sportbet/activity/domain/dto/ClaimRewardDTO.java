package com.sportbet.activity.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ClaimRewardDTO {

    @NotBlank(message = "活动编码不能为空")
    private String activityCode;
}
