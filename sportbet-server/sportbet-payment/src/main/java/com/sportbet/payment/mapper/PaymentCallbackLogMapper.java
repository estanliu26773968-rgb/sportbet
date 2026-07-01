package com.sportbet.payment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.payment.domain.entity.PaymentCallbackLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PaymentCallbackLogMapper extends BaseMapper<PaymentCallbackLog> {

    PaymentCallbackLog selectByCallbackId(@Param("callbackId") String callbackId);
}
