package com.sportbet.sportsbook.parlay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayConfig;
import org.apache.ibatis.annotations.Param;

public interface ParlayConfigMapper extends BaseMapper<ParlayConfig> {

    ParlayConfig selectByTenantId(@Param("tenantId") Long tenantId);
}
