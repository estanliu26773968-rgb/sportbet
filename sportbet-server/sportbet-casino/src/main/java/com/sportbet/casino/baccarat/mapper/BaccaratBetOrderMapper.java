package com.sportbet.casino.baccarat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.baccarat.entity.BaccaratBetOrder;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface BaccaratBetOrderMapper extends BaseMapper<BaccaratBetOrder> {

    BaccaratBetOrder selectByOrderNo(@Param("orderNo") String orderNo);

    BaccaratBetOrder selectByOrderNoForUpdate(@Param("orderNo") String orderNo);

    BaccaratBetOrder selectByUserRound(@Param("userId") Long userId, @Param("roundId") Long roundId);

    List<BaccaratBetOrder> selectUnsettledByRound(@Param("roundId") Long roundId);

    List<BaccaratBetOrder> selectByRoundId(@Param("roundId") Long roundId);
}
