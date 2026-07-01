package com.sportbet.casino.blackjack.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.casino.blackjack.domain.entity.BlackjackHand;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface BlackjackHandMapper extends BaseMapper<BlackjackHand> {

    List<BlackjackHand> selectByOrderNo(String orderNo);
}
