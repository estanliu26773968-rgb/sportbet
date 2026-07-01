package com.sportbet.lottery.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.lottery.domain.entity.LotteryBetLine;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface LotteryBetLineMapper extends BaseMapper<LotteryBetLine> {

    List<LotteryBetLine> selectByOrderNo(@Param("orderNo") String orderNo);
}
