package com.sportbet.lottery.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.lottery.domain.entity.LotteryOrder;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface LotteryOrderMapper extends BaseMapper<LotteryOrder> {

    LotteryOrder selectByOrderNo(@Param("orderNo") String orderNo);

    LotteryOrder selectByOrderNoForUpdate(@Param("orderNo") String orderNo);

    List<LotteryOrder> selectPendingByIssue(@Param("lotteryType") String lotteryType,
                                            @Param("issueNo") String issueNo);

    List<LotteryOrder> selectPendingByChase(@Param("chaseNo") String chaseNo);
}
