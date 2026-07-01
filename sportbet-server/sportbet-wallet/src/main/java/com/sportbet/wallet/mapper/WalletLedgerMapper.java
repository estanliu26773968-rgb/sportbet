package com.sportbet.wallet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.wallet.domain.entity.WalletLedger;
import org.apache.ibatis.annotations.Param;

public interface WalletLedgerMapper extends BaseMapper<WalletLedger> {

    WalletLedger selectByIdempotent(@Param("bizType") String bizType,
                                    @Param("bizOrderNo") String bizOrderNo,
                                    @Param("direction") String direction);
}
