package com.sportbet.sportsbook.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.sportsbook.domain.entity.OddsInfo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface OddsInfoMapper extends BaseMapper<OddsInfo> {

    List<OddsInfo> selectByMatchId(@Param("matchId") Long matchId);

    OddsInfo selectByIdForUpdate(@Param("id") Long id);
}
