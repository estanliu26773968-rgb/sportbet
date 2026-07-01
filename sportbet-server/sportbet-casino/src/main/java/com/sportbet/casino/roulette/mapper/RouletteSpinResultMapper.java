package com.sportbet.casino.roulette.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.roulette.domain.entity.RouletteSpinResult;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RouletteSpinResultMapper extends BaseMapper<RouletteSpinResult> {

    RouletteSpinResult selectByOrderNo(String orderNo);
}
