package com.sportbet.lottery.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.lottery.domain.entity.LotterySettlement;
import org.apache.ibatis.annotations.Param;

public interface LotterySettlementMapper extends BaseMapper<LotterySettlement> {

    LotterySettlement selectByCallbackAndOrder(@Param("callbackId") String callbackId,
                                               @Param("orderNo") String orderNo);

    LotterySettlement selectByOrderNo(@Param("orderNo") String orderNo);
}
