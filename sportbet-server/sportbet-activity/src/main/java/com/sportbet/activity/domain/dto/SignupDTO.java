package com.sportbet.activity.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SignupDTO {

    @NotBlank(message = "活动编码不能为空")
    private String activityCode;
}
