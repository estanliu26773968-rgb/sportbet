package com.sportbet.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.activity.domain.entity.ActivityRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ActivityRecordMapper extends BaseMapper<ActivityRecord> {

    ActivityRecord selectByActivityAndUser(@Param("activityId") Long activityId, @Param("userId") Long userId);

    ActivityRecord selectByActivityAndUserForUpdate(@Param("activityId") Long activityId, @Param("userId") Long userId);
}
