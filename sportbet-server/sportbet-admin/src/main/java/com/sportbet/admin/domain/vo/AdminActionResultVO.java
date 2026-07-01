package com.sportbet.admin.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AdminActionResultVO {

    private Boolean success;
    private String message;
}
