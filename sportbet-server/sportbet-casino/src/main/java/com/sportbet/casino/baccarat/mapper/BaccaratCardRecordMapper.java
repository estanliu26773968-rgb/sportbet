package com.sportbet.casino.baccarat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.baccarat.entity.BaccaratCardRecord;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface BaccaratCardRecordMapper extends BaseMapper<BaccaratCardRecord> {

    List<BaccaratCardRecord> selectByRoundId(@Param("roundId") Long roundId);
}
