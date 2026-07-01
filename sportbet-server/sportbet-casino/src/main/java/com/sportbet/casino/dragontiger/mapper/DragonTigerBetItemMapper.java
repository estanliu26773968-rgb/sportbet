package com.sportbet.casino.dragontiger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.dragontiger.domain.entity.DragonTigerBetItem;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DragonTigerBetItemMapper extends BaseMapper<DragonTigerBetItem> {

    List<DragonTigerBetItem> selectByOrderNo(String orderNo);
}
