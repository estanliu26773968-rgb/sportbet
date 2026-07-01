package com.sportbet.admin.domain.dto;

import lombok.Data;

@Data
public class AdminPageQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 20;
}
