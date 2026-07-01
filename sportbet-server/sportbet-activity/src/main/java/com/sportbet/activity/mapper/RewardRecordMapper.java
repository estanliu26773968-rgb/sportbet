package com.sportbet.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.activity.domain.entity.RewardRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Mapper
public interface RewardRecordMapper extends BaseMapper<RewardRecord> {

    RewardRecord selectByRewardNo(@Param("rewardNo") String rewardNo);

    RewardRecord selectByUserActivityAndDate(@Param("userId") Long userId,
                                             @Param("activityId") Long activityId,
                                             @Param("claimDate") LocalDate claimDate);

    List<RewardRecord> selectLockedRewards(@Param("userId") Long userId);

    BigDecimal sumLockedBonus(@Param("userId") Long userId);

    BigDecimal sumRemainTurnover(@Param("userId") Long userId);
}
