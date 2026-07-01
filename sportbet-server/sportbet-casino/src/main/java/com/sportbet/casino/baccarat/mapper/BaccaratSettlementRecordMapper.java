package com.sportbet.casino.baccarat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.baccarat.entity.BaccaratSettlementRecord;
import org.apache.ibatis.annotations.Param;

public interface BaccaratSettlementRecordMapper extends BaseMapper<BaccaratSettlementRecord> {

    BaccaratSettlementRecord selectByOrderId(@Param("orderId") Long orderId);

    BaccaratSettlementRecord selectByOrderNo(@Param("orderNo") String orderNo);
}
