package com.sportbet.agent.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "邀请码绑定/邀请请求")
public class InviteDTO {

    @Schema(description = "邀请码（会员绑定时填写）")
    private String inviteCode;
}
