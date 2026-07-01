package com.sportbet.admin.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminRewardReissueDTO {

    @NotBlank(message = "奖励单号不能为空")
    private String rewardNo;

    private String reason;
}
