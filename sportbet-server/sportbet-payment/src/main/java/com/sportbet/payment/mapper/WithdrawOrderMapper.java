package com.sportbet.payment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.payment.domain.entity.WithdrawOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WithdrawOrderMapper extends BaseMapper<WithdrawOrder> {

    WithdrawOrder selectByOrderNo(@Param("orderNo") String orderNo);

    WithdrawOrder selectByOrderNoForUpdate(@Param("orderNo") String orderNo);
}
