package com.sportbet.lottery.scheduler;

import com.sportbet.lottery.domain.entity.LotteryIssue;
import com.sportbet.lottery.domain.enums.IssueStatus;
import com.sportbet.lottery.mapper.LotteryIssueMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
public class LotteryIssueScheduler {

    private final LotteryIssueMapper lotteryIssueMapper;

    public LotteryIssueScheduler(LotteryIssueMapper lotteryIssueMapper) {
        this.lotteryIssueMapper = lotteryIssueMapper;
    }

    @Scheduled(fixedRate = 60000)
    @Transactional(rollbackFor = Exception.class)
    public void closeExpiredIssues() {
        List<LotteryIssue> expired = lotteryIssueMapper.selectExpiredOnSale(LocalDateTime.now());
        for (LotteryIssue issue : expired) {
            issue.setStatus(IssueStatus.CLOSED.getCode());
            issue.setUpdatedAt(LocalDateTime.now());
            lotteryIssueMapper.updateById(issue);
            log.info("lottery issue closed, type={}, issueNo={}", issue.getLotteryType(), issue.getIssueNo());
        }
    }
}
