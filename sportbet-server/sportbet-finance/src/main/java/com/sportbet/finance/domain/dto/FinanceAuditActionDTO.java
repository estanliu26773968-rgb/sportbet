package com.sportbet.finance.domain.dto;

import lombok.Data;

@Data
public class FinanceAuditActionDTO {
    private String action;
    private String remark;
    private Boolean approved;
    private Boolean freezeAccount;
}
