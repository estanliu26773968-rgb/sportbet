package com.sportbet.admin.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminOddsQueryDTO extends AdminPageQueryDTO {

    private Long matchId;
    private String marketType;
    private Integer status;
}
