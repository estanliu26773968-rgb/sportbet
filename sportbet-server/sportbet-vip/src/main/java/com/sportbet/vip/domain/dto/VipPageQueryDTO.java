package com.sportbet.vip.domain.dto;

import lombok.Data;

@Data
public class VipPageQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
