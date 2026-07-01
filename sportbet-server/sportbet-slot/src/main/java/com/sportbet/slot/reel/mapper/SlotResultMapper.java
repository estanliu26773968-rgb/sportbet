package com.sportbet.slot.reel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.slot.reel.domain.entity.SlotResult;
import org.apache.ibatis.annotations.Param;

public interface SlotResultMapper extends BaseMapper<SlotResult> {

    SlotResult selectByOrderNo(@Param("orderNo") String orderNo);
}
