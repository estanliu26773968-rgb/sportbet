package com.sportbet.sportsbook.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.sportsbook.domain.entity.BetOrder;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

public interface BetOrderMapper extends BaseMapper<BetOrder> {

    BetOrder selectByOrderNo(@Param("orderNo") String orderNo);

    BetOrder selectByOrderNoForUpdate(@Param("orderNo") String orderNo);

    List<BetOrder> selectUnsettledByMatchId(@Param("matchId") Long matchId);

    BetOrder selectByUserAndIdempotent(@Param("userId") Long userId, @Param("idempotentKey") String idempotentKey);

    int transitionToSettled(@Param("orderNo") String orderNo,
                            @Param("fromStatus") int fromStatus,
                            @Param("toStatus") int toStatus,
                            @Param("settleResult") String settleResult,
                            @Param("actualWin") BigDecimal actualWin);
}
