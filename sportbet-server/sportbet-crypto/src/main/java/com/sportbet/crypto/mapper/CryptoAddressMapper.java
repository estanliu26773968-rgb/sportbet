package com.sportbet.crypto.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.crypto.domain.entity.CryptoAddress;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CryptoAddressMapper extends BaseMapper<CryptoAddress> {

    CryptoAddress selectByUserAndChain(@Param("userId") Long userId, @Param("chainType") String chainType);

    CryptoAddress selectByAddress(@Param("address") String address);
}
