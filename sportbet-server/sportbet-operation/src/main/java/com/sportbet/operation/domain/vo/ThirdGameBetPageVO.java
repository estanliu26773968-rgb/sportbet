package com.sportbet.operation.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ThirdGameBetPageVO {

    private Long total;
    private List<ThirdGameBetOrderVO> records;
    private ThirdGameBetSummaryVO summary;
}
