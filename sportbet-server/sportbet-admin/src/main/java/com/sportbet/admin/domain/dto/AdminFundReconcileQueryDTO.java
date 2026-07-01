package com.sportbet.admin.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminFundReconcileQueryDTO extends AdminWalletQueryDTO {

    /** true=账实一致, false=账实不一致 */
    private Boolean consistent;
}
