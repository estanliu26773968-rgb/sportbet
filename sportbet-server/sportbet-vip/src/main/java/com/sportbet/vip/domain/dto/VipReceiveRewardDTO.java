package com.sportbet.vip.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VipReceiveRewardDTO {
    @NotNull(message = "recordId不能为空")
    private Long recordId;
}
