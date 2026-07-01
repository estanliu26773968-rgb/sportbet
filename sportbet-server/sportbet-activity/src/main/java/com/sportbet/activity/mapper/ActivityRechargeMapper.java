package com.sportbet.activity.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Mapper
public interface ActivityRechargeMapper {

    int countSuccessRecharge(@Param("userId") Long userId);

    BigDecimal sumSuccessAmountByUserAndDate(@Param("userId") Long userId,
                                             @Param("startAt") LocalDateTime startAt,
                                             @Param("endAt") LocalDateTime endAt);
}
