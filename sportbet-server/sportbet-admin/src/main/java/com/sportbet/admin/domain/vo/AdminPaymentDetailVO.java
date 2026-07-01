package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class AdminPaymentDetailVO {

    private String orderNo;
    private Long userId;
    private BigDecimal amount;
    private BigDecimal actualAmount;
    private Integer status;
    private String statusDesc;
    private LocalDateTime paidAt;
    private List<AdminCallbackLogVO> callbackLogs;
}
