package com.sportbet.admin.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AdminOddsUpdateDTO {

    @NotNull(message = "赔率ID不能为空")
    private Long oddsId;

    @DecimalMin(value = "1.01", message = "赔率必须大于等于1.01")
    private BigDecimal odds;

    private Integer status;
}
