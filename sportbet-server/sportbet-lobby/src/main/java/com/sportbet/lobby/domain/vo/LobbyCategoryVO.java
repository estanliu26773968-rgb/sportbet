package com.sportbet.lobby.domain.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LobbyCategoryVO {

    private String code;
    private String name;
    private String icon;
    private Integer sortOrder;
}
