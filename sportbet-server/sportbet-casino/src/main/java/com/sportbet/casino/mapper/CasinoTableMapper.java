package com.sportbet.casino.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.domain.entity.CasinoTable;
import org.apache.ibatis.annotations.Param;

public interface CasinoTableMapper extends BaseMapper<CasinoTable> {

    CasinoTable selectByIdForUpdate(@Param("id") Long id);
}
