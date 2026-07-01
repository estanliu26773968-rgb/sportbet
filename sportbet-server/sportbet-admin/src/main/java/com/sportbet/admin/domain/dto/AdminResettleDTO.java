package com.sportbet.admin.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminResettleDTO {

    @NotBlank(message = "订单号不能为空")
    private String orderNo;

    private String reason;
}
