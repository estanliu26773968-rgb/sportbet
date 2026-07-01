package com.sportbet.payment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.payment.domain.entity.RechargeOrder;
import com.sportbet.payment.domain.vo.PaymentChannelStatsRow;
import com.sportbet.payment.domain.vo.RechargeDailyReportRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface RechargeOrderMapper extends BaseMapper<RechargeOrder> {

    RechargeOrder selectByOrderNo(@Param("orderNo") String orderNo);

    RechargeOrder selectByOrderNoForUpdate(@Param("orderNo") String orderNo);

    BigDecimal sumSuccessAmountByChannelAndDate(@Param("channelId") Long channelId,
                                                @Param("userId") Long userId,
                                                @Param("startAt") LocalDateTime startAt,
                                                @Param("endAt") LocalDateTime endAt);

    BigDecimal sumPlatformAmountByChannelAndDate(@Param("channelId") Long channelId,
                                                 @Param("reconDate") LocalDate reconDate);

    int countPlatformByChannelAndDate(@Param("channelId") Long channelId,
                                      @Param("reconDate") LocalDate reconDate);

    List<PaymentChannelStatsRow> selectChannelStats(@Param("startAt") LocalDateTime startAt,
                                                   @Param("endAt") LocalDateTime endAt);

    List<RechargeDailyReportRow> selectDailyReport(@Param("startAt") LocalDateTime startAt,
                                                   @Param("endAt") LocalDateTime endAt);
}
