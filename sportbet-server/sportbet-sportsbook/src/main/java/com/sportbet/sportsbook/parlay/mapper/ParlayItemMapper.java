package com.sportbet.sportsbook.parlay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface ParlayItemMapper extends BaseMapper<ParlayItem> {

    List<ParlayItem> selectByParlayOrderId(@Param("parlayOrderId") Long parlayOrderId);

    List<ParlayItem> selectUnsettledByMatchId(@Param("matchId") Long matchId);
}
