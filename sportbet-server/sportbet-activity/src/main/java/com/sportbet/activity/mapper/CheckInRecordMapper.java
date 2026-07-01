package com.sportbet.activity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.activity.domain.entity.CheckInRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface CheckInRecordMapper extends BaseMapper<CheckInRecord> {

    CheckInRecord selectByUserAndDate(@Param("userId") Long userId, @Param("checkInDate") LocalDate checkInDate);

    CheckInRecord selectLatestByUser(@Param("userId") Long userId);

    List<CheckInRecord> selectRecentByUser(@Param("userId") Long userId, @Param("limit") int limit);
}
