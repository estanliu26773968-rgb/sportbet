package com.sportbet.casino.roulette.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.roulette.domain.entity.RouletteBetItem;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface RouletteBetItemMapper extends BaseMapper<RouletteBetItem> {

    List<RouletteBetItem> selectByOrderNo(String orderNo);
}
