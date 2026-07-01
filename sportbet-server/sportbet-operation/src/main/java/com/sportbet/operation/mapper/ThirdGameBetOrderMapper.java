package com.sportbet.operation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.operation.domain.dto.ThirdGameBetQueryDTO;
import com.sportbet.operation.domain.vo.ThirdGameBetSummaryVO;
import com.sportbet.operation.domain.entity.ThirdGameBetOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ThirdGameBetOrderMapper extends BaseMapper<ThirdGameBetOrder> {

    ThirdGameBetSummaryVO summarize(@Param("q") ThirdGameBetQueryDTO query);
}
