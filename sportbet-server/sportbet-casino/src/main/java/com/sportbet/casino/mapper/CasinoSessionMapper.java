package com.sportbet.casino.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.domain.entity.CasinoSession;
import org.apache.ibatis.annotations.Param;

public interface CasinoSessionMapper extends BaseMapper<CasinoSession> {

    CasinoSession selectActiveByUserAndTable(@Param("userId") Long userId, @Param("tableId") Long tableId);

    CasinoSession selectByIdForUpdate(@Param("id") Long id);
}
