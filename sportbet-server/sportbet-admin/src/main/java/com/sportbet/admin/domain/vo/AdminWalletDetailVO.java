package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class AdminWalletDetailVO {

    private Long userId;
    private BigDecimal fiatBalance;
    private BigDecimal fiatFrozen;
    private BigDecimal usdtBalance;
    private BigDecimal usdtFrozen;
    private List<AdminWalletVO> accounts;
}
