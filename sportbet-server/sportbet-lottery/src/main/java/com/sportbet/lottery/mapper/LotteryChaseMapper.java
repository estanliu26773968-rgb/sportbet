package com.sportbet.lottery.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.lottery.domain.entity.LotteryChase;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface LotteryChaseMapper extends BaseMapper<LotteryChase> {

    LotteryChase selectByChaseNoForUpdate(@Param("chaseNo") String chaseNo);

    List<LotteryChase> selectActiveChases();
}
