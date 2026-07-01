package com.sportbet.agent.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class InviteVO {

    private String inviteCode;
    private String agentCode;
    private String agentLevel;
    private String message;
}
