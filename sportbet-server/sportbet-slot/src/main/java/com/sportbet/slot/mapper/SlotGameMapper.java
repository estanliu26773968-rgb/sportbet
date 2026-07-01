package com.sportbet.slot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.slot.domain.entity.SlotGame;
import org.apache.ibatis.annotations.Param;

public interface SlotGameMapper extends BaseMapper<SlotGame> {

    SlotGame selectByIdForUpdate(@Param("id") Long id);
}
