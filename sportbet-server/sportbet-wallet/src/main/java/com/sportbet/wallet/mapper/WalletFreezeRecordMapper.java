package com.sportbet.wallet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.wallet.domain.entity.WalletFreezeRecord;
import org.apache.ibatis.annotations.Param;

public interface WalletFreezeRecordMapper extends BaseMapper<WalletFreezeRecord> {

    WalletFreezeRecord selectActiveByBizOrder(@Param("bizType") String bizType,
                                              @Param("bizOrderNo") String bizOrderNo);
}
