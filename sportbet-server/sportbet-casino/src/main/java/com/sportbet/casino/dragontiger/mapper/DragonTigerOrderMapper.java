package com.sportbet.casino.dragontiger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.dragontiger.domain.entity.DragonTigerOrder;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DragonTigerOrderMapper extends BaseMapper<DragonTigerOrder> {

    DragonTigerOrder selectByOrderNo(String orderNo);

    DragonTigerOrder selectByOrderNoForUpdate(String orderNo);
}
