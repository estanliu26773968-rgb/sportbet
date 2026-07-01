package com.sportbet.slot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.slot.domain.entity.SlotJackpot;
import org.apache.ibatis.annotations.Param;

public interface SlotJackpotMapper extends BaseMapper<SlotJackpot> {

    SlotJackpot selectBySpinId(@Param("spinId") Long spinId);
}
