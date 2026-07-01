package com.sportbet.casino.baccarat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "百家乐桌台保存(运营)")
public class BaccaratAdminTableSaveDTO {

    @Schema(description = "桌台ID，更新时必填")
    private Long id;

    @NotBlank
    @Schema(description = "桌台编码")
    private String tableCode;

    @NotBlank
    @Schema(description = "桌台名称")
    private String tableName;

    @NotBlank
    @Schema(description = "桌台类型 CLASSIC/SPEED/FLAGSHIP")
    private String tableType;

    @Schema(description = "厅别")
    private String hallCode = "MAIN";

    @NotNull
    @Schema(description = "最小下注")
    private BigDecimal minBet;

    @NotNull
    @Schema(description = "最大下注")
    private BigDecimal maxBet;

    @Schema(description = "各玩法限红JSON")
    private String betLimitJson;

    @Schema(description = "荷官名称")
    private String dealerName;

    @Schema(description = "直播地址")
    private String streamUrl;

    @Schema(description = "状态 0维护 1开放 2关闭")
    private Integer status = 1;

    @Schema(description = "排序")
    private Integer sortOrder = 0;
}
