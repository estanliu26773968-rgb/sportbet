package com.sportbet.casino.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.domain.entity.CasinoBetOrder;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CasinoBetOrderMapper extends BaseMapper<CasinoBetOrder> {

    CasinoBetOrder selectByOrderNo(@Param("orderNo") String orderNo);

    CasinoBetOrder selectByOrderNoForUpdate(@Param("orderNo") String orderNo);

    List<CasinoBetOrder> selectUnsettledByTableAndRound(@Param("tableId") Long tableId,
                                                        @Param("roundNo") String roundNo);

    CasinoBetOrder selectByUserTableRound(@Param("userId") Long userId,
                                          @Param("tableId") Long tableId,
                                          @Param("roundNo") String roundNo);
}
