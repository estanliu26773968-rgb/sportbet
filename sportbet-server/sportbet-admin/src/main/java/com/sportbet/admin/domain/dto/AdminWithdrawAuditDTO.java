package com.sportbet.admin.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminWithdrawAuditDTO {

    @NotBlank(message = "订单号不能为空")
    private String orderNo;

    /** FIAT / USDT */
    @NotBlank(message = "提款类型不能为空")
    private String withdrawType;

    /** APPROVE / REJECT / MARK_PAID */
    @NotBlank(message = "审核动作不能为空")
    private String action;

    private String remark;
}
