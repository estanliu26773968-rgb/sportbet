package com.sportbet.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.activity.domain.entity.TurnoverStatistics;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Mapper
public interface TurnoverStatisticsMapper extends BaseMapper<TurnoverStatistics> {

    TurnoverStatistics selectByUserSourceDateActivity(@Param("userId") Long userId,
                                                      @Param("sourceType") String sourceType,
                                                      @Param("statDate") LocalDate statDate,
                                                      @Param("activityId") Long activityId);

    TurnoverStatistics selectByUserSourceDateActivityForUpdate(@Param("userId") Long userId,
                                                               @Param("sourceType") String sourceType,
                                                               @Param("statDate") LocalDate statDate,
                                                               @Param("activityId") Long activityId);

    BigDecimal sumDailyByUser(@Param("userId") Long userId, @Param("statDate") LocalDate statDate);

    BigDecimal sumTotalByUser(@Param("userId") Long userId);

    BigDecimal sumActivityTurnover(@Param("userId") Long userId,
                                   @Param("activityId") Long activityId,
                                   @Param("startDate") LocalDate startDate);

    List<TurnoverStatistics> selectByUserAndDate(@Param("userId") Long userId,
                                                 @Param("statDate") LocalDate statDate);
}
