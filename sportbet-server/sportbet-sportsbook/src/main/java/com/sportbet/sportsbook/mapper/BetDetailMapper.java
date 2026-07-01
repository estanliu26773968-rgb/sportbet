package com.sportbet.sportsbook.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.sportsbook.domain.entity.BetDetail;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface BetDetailMapper extends BaseMapper<BetDetail> {

    List<BetDetail> selectByOrderNo(@Param("orderNo") String orderNo);

    List<BetDetail> selectByBetOrderId(@Param("betOrderId") Long betOrderId);

    List<BetDetail> selectUnsettledByMatchId(@Param("matchId") Long matchId);
}
