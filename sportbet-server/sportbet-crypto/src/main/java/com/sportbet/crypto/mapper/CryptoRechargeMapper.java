package com.sportbet.crypto.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.crypto.domain.entity.CryptoRecharge;
import com.sportbet.crypto.domain.vo.CryptoRechargeDailyReportRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CryptoRechargeMapper extends BaseMapper<CryptoRecharge> {

    CryptoRecharge selectByTxHash(@Param("txHash") String txHash);

    CryptoRecharge selectByTxHashForUpdate(@Param("txHash") String txHash);

    List<CryptoRechargeDailyReportRow> selectDailyReport(@Param("startAt") LocalDateTime startAt,
                                                         @Param("endAt") LocalDateTime endAt);
}
