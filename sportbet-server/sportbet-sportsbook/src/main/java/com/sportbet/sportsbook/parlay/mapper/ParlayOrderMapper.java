package com.sportbet.sportsbook.parlay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayOrder;
import org.apache.ibatis.annotations.Param;

public interface ParlayOrderMapper extends BaseMapper<ParlayOrder> {

    ParlayOrder selectByOrderNo(@Param("orderNo") String orderNo);

    ParlayOrder selectByOrderNoForUpdate(@Param("orderNo") String orderNo);

    ParlayOrder selectByUserAndIdempotent(@Param("userId") Long userId, @Param("idempotentKey") String idempotentKey);

    int transitionToSettled(@Param("orderNo") String orderNo,
                            @Param("fromStatus") String fromStatus,
                            @Param("toStatus") String toStatus,
                            @Param("settleStatus") String settleStatus,
                            @Param("actualWin") java.math.BigDecimal actualWin);
}
