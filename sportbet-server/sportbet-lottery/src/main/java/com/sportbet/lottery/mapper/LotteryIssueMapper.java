package com.sportbet.lottery.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sportbet.lottery.domain.entity.LotteryIssue;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface LotteryIssueMapper extends BaseMapper<LotteryIssue> {

    LotteryIssue selectByTypeAndIssueNo(@Param("lotteryType") String lotteryType,
                                        @Param("issueNo") String issueNo);

    LotteryIssue selectByTypeAndIssueNoForUpdate(@Param("lotteryType") String lotteryType,
                                                 @Param("issueNo") String issueNo);

    LotteryIssue selectCurrentOnSale(@Param("lotteryType") String lotteryType);

    LotteryIssue selectNextIssue(@Param("lotteryType") String lotteryType,
                                 @Param("issueNo") String issueNo);

    List<LotteryIssue> selectExpiredOnSale(@Param("now") LocalDateTime now);

    LotteryIssue selectLatestByType(@Param("lotteryType") String lotteryType);
}
