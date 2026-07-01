package com.sportbet.slot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.slot.domain.entity.SlotSpinRecord;
import org.apache.ibatis.annotations.Param;

public interface SlotSpinRecordMapper extends BaseMapper<SlotSpinRecord> {

    SlotSpinRecord selectBySpinNo(@Param("spinNo") String spinNo);

    SlotSpinRecord selectBySpinNoForUpdate(@Param("spinNo") String spinNo);

    SlotSpinRecord selectByProviderTxId(@Param("providerTransactionId") String providerTransactionId);
}
