package com.sportbet.payment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.payment.domain.entity.PaymentChannel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PaymentChannelMapper extends BaseMapper<PaymentChannel> {

    PaymentChannel selectByChannelCode(@Param("channelCode") String channelCode);

    PaymentChannel selectByMerchantId(@Param("merchantId") String merchantId);

    List<PaymentChannel> selectEnabledInboundChannels();
}
