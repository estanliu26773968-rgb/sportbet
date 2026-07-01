package com.sportbet.admin.domain.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminMatchQueryDTO extends AdminPageQueryDTO {

    private String sportType;
    private String matchStatus;
    private String leagueName;
    private String homeTeam;
}
