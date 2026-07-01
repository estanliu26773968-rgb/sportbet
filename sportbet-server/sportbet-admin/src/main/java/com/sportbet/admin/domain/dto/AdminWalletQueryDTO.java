package com.sportbet.admin.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminWalletQueryDTO extends AdminPageQueryDTO {

    private Long userId;
    private String accountType;
}
