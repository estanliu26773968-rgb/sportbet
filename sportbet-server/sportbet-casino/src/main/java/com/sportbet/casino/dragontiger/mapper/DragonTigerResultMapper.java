package com.sportbet.casino.dragontiger.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.dragontiger.domain.entity.DragonTigerResult;
import com.sportbet.casino.dragontiger.domain.vo.DtHistoryItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DragonTigerResultMapper extends BaseMapper<DragonTigerResult> {

    List<DtHistoryItemVO> selectRecentByTable(@Param("tableId") Long tableId, @Param("limit") int limit);
}
