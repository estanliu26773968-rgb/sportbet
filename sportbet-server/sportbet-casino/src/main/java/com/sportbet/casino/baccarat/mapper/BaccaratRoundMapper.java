package com.sportbet.casino.baccarat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.baccarat.entity.BaccaratRound;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface BaccaratRoundMapper extends BaseMapper<BaccaratRound> {

    BaccaratRound selectByIdForUpdate(@Param("id") Long id);

    BaccaratRound selectActiveRound(@Param("tableId") Long tableId);

    BaccaratRound selectByRoundNo(@Param("tableId") Long tableId, @Param("roundNo") String roundNo);

    List<BaccaratRound> selectRecentCompleted(@Param("tableId") Long tableId, @Param("limit") int limit);

    List<BaccaratRound> selectByStatus(@Param("status") String status);
}
