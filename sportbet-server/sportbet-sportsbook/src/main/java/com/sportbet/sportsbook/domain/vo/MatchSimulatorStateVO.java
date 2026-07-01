package com.sportbet.sportsbook.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MatchSimulatorStateVO {

    private MatchVO match;
    private List<OddsVO> odds;
}
