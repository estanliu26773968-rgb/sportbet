package com.sportbet.operation.scheduler;

import com.sportbet.operation.service.PromotionRewardService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PromotionRewardAutoIssueScheduler {

    private static final Logger log = LoggerFactory.getLogger(PromotionRewardAutoIssueScheduler.class);

    private final PromotionRewardService promotionRewardService;

    public PromotionRewardAutoIssueScheduler(PromotionRewardService promotionRewardService) {
        this.promotionRewardService = promotionRewardService;
    }

    /** 每5分钟自动发放已审核通过且开启自动发放的活动奖励 */
    @Scheduled(cron = "0 */5 * * * ?")
    public void autoIssueApprovedRewards() {
        try {
            int issued = promotionRewardService.autoIssueApprovedRecords();
            if (issued > 0) {
                log.info("Promotion reward auto issue done: issued={}", issued);
            }
        } catch (Exception ex) {
            log.error("Promotion reward auto issue failed", ex);
        }
    }
}
