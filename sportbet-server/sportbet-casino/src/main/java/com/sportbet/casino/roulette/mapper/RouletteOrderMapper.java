package com.sportbet.casino.roulette.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.roulette.domain.entity.RouletteOrder;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RouletteOrderMapper extends BaseMapper<RouletteOrder> {

    RouletteOrder selectByOrderNo(String orderNo);

    RouletteOrder selectByOrderNoForUpdate(String orderNo);
}
