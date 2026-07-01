package com.sportbet.slot.reel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.slot.reel.domain.entity.SlotOrder;
import org.apache.ibatis.annotations.Param;

public interface SlotOrderMapper extends BaseMapper<SlotOrder> {

    SlotOrder selectByOrderNo(@Param("orderNo") String orderNo);

    SlotOrder selectByOrderNoForUpdate(@Param("orderNo") String orderNo);
}
