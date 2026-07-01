package com.sportbet.casino.blackjack.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.blackjack.domain.entity.BlackjackOrder;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BlackjackOrderMapper extends BaseMapper<BlackjackOrder> {

    BlackjackOrder selectByOrderNo(String orderNo);

    BlackjackOrder selectByOrderNoForUpdate(String orderNo);
}
