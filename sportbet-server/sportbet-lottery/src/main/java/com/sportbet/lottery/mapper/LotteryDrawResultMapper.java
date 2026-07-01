package com.sportbet.lottery.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.lottery.domain.entity.LotteryDrawResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface LotteryDrawResultMapper extends BaseMapper<LotteryDrawResult> {

    LotteryDrawResult selectByCallbackId(@Param("callbackId") String callbackId);
}
