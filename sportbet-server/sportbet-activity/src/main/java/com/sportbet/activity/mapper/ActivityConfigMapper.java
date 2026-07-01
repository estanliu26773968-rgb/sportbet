package com.sportbet.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.activity.domain.entity.ActivityConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ActivityConfigMapper extends BaseMapper<ActivityConfig> {

    ActivityConfig selectByCode(@Param("activityCode") String activityCode);

    ActivityConfig selectByIdForUpdate(@Param("id") Long id);

    List<ActivityConfig> selectActiveActivities();
}
