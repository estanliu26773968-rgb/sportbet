package com.sportbet.slot.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "创建老虎机会话")
public class SessionCreateDTO {

    @NotNull
    @Schema(description = "游戏ID")
    private Long gameId;
}
