package com.sportbet.casino.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.domain.entity.CasinoSettlement;
import org.apache.ibatis.annotations.Param;

public interface CasinoSettlementMapper extends BaseMapper<CasinoSettlement> {

    CasinoSettlement selectByCallbackId(@Param("callbackId") String callbackId);

    CasinoSettlement selectByOrderNo(@Param("orderNo") String orderNo);
}
