package com.sportbet.lottery.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "取消追号请求")
public class ChaseCancelDTO {

    @NotBlank
    @Schema(description = "追号单号")
    private String chaseNo;
}
