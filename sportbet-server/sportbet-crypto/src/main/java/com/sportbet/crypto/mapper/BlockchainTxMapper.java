package com.sportbet.crypto.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.crypto.domain.entity.BlockchainTx;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BlockchainTxMapper extends BaseMapper<BlockchainTx> {

    BlockchainTx selectByTxHash(@Param("txHash") String txHash);
}
