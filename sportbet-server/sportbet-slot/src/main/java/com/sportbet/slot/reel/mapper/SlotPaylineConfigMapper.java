package com.sportbet.slot.reel.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.slot.reel.domain.entity.SlotPaylineConfig;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SlotPaylineConfigMapper extends BaseMapper<SlotPaylineConfig> {

    List<SlotPaylineConfig> selectEnabledByGameCode(@Param("gameCode") String gameCode);
}
