package com.sportbet.activity.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SignupVO {

    private String activityCode;
    private String recordNo;
    private String message;
}
