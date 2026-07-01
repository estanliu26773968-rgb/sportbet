package com.sportbet.wallet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.wallet.domain.entity.WalletAccount;
import org.apache.ibatis.annotations.Param;

public interface WalletAccountMapper extends BaseMapper<WalletAccount> {

    WalletAccount selectByUserAndType(@Param("userId") Long userId,
                                      @Param("accountType") String accountType,
                                      @Param("currency") String currency,
                                      @Param("chainType") String chainType);

    WalletAccount selectForUpdate(@Param("id") Long id);
}
