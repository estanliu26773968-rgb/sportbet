package com.sportbet.casino.baccarat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.baccarat.entity.BaccaratTable;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface BaccaratTableMapper extends BaseMapper<BaccaratTable> {

    BaccaratTable selectByIdForUpdate(@Param("id") Long id);

    List<BaccaratTable> selectOpenTables(@Param("tenantId") Long tenantId);

    BaccaratTable selectByTableCode(@Param("tenantId") Long tenantId, @Param("tableCode") String tableCode);
}
