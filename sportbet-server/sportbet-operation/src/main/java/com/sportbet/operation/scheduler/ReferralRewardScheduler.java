package com.sportbet.operation.scheduler;

import com.sportbet.operation.service.OperationAdminService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

@Component
public class ReferralRewardScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReferralRewardScheduler.class);
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final OperationAdminService operationAdminService;

    public ReferralRewardScheduler(OperationAdminService operationAdminService) {
        this.operationAdminService = operationAdminService;
    }

    /** 每月最后一天 23:59 自动统计当月推荐鼓励金名单 */
    @Scheduled(cron = "0 59 23 L * ?")
    public void generateMonthlyReferralRewards() {
        String statMonth = YearMonth.now().format(MONTH_FMT);
        try {
            int created = operationAdminService.generateReferralList(statMonth, 0L, "system-scheduler");
            log.info("Referral reward monthly stat done: month={}, created={}", statMonth, created);
        } catch (Exception ex) {
            log.error("Referral reward monthly stat failed: month={}", statMonth, ex);
        }
    }
}
