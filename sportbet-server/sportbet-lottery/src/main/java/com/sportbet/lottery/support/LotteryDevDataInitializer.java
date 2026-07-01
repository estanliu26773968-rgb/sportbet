package com.sportbet.lottery.support;

import com.sportbet.lottery.domain.vo.IssueVO;
import com.sportbet.lottery.properties.LotteryProperties;
import com.sportbet.lottery.service.LotteryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LotteryDevDataInitializer implements ApplicationRunner {

    private final LotteryService lotteryService;
    private final LotteryProperties lotteryProperties;

    @Override
    public void run(ApplicationArguments args) {
        if (!lotteryProperties.isDevDataSeedEnabled()) {
            return;
        }
        try {
            IssueVO issue = lotteryService.getCurrentIssue("SSQ");
            log.info("Lottery dev data ensured: issueNo={}", issue.getIssueNo());
        } catch (Exception ex) {
            log.warn("Failed to ensure lottery issue on startup: {}", ex.getMessage());
        }
    }
}
