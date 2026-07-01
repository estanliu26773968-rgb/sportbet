package com.sportbet.slot.reel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.slot.reel.domain.entity.SlotSymbolConfig;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SlotSymbolConfigMapper extends BaseMapper<SlotSymbolConfig> {

    List<SlotSymbolConfig> selectEnabledByGameCode(@Param("gameCode") String gameCode);
}
