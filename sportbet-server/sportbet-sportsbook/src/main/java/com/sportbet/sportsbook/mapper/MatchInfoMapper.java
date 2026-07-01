package com.sportbet.sportsbook.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import org.apache.ibatis.annotations.Param;

public interface MatchInfoMapper extends BaseMapper<MatchInfo> {

    MatchInfo selectByIdForUpdate(@Param("id") Long id);
}
