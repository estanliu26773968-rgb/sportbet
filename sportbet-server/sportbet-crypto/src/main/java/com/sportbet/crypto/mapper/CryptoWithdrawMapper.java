package com.sportbet.crypto.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.crypto.domain.entity.CryptoWithdraw;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CryptoWithdrawMapper extends BaseMapper<CryptoWithdraw> {

    CryptoWithdraw selectByWithdrawNo(@Param("withdrawNo") String withdrawNo);

    CryptoWithdraw selectByWithdrawNoForUpdate(@Param("withdrawNo") String withdrawNo);

    CryptoWithdraw selectByTxHash(@Param("txHash") String txHash);
}
