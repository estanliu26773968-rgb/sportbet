package com.sportbet.casino.baccarat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.baccarat.entity.BaccaratStatistics;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

public interface BaccaratStatisticsMapper extends BaseMapper<BaccaratStatistics> {

    BaccaratStatistics selectByDateAndTable(@Param("tenantId") Long tenantId,
                                            @Param("statDate") LocalDate statDate,
                                            @Param("tableId") Long tableId);

    List<BaccaratStatistics> selectByDateRange(@Param("tenantId") Long tenantId,
                                               @Param("startDate") LocalDate startDate,
                                               @Param("endDate") LocalDate endDate);
}
