package com.sportbet.slot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.slot.domain.entity.SlotSession;
import org.apache.ibatis.annotations.Param;

public interface SlotSessionMapper extends BaseMapper<SlotSession> {

    SlotSession selectByIdForUpdate(@Param("id") Long id);

    SlotSession selectActiveByUserAndGame(@Param("userId") Long userId, @Param("gameId") Long gameId);
}
