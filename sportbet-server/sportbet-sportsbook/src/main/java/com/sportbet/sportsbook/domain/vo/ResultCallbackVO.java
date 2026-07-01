package com.sportbet.sportsbook.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ResultCallbackVO {

    private String code;
    private String message;
}
