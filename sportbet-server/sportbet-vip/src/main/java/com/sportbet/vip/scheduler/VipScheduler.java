package com.sportbet.vip.scheduler;

import com.sportbet.vip.service.VipService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class VipScheduler {

    private static final Logger log = LoggerFactory.getLogger(VipScheduler.class);

    private final VipService vipService;

    public VipScheduler(VipService vipService) {
        this.vipService = vipService;
    }

    /** 每日 01:00 统计昨日成长值 */
    @Scheduled(cron = "0 0 1 * * ?")
    public void dailyGrowth() {
        try {
            LocalDate yesterday = LocalDate.now().minusDays(1);
            int count = vipService.runDailyGrowth(yesterday);
            log.info("VIP daily growth done: date={}, users={}", yesterday, count);
        } catch (Exception ex) {
            log.error("VIP daily growth failed", ex);
        }
    }

    /** 每日 00:00 发放昨日返水 */
    @Scheduled(cron = "0 0 0 * * ?")
    public void dailyRebate() {
        try {
            LocalDate yesterday = LocalDate.now().minusDays(1);
            int count = vipService.runDailyRebate(yesterday);
            log.info("VIP daily rebate done: date={}, count={}", yesterday, count);
        } catch (Exception ex) {
            log.error("VIP daily rebate failed", ex);
        }
    }

    /** 每日 02:00 保级检查与降级 */
    @Scheduled(cron = "0 0 2 * * ?")
    public void retentionDowngrade() {
        try {
            int count = vipService.runRetentionDowngrade();
            if (count > 0) {
                log.info("VIP retention downgrade: count={}", count);
            }
        } catch (Exception ex) {
            log.error("VIP retention downgrade failed", ex);
        }
    }

    /** 每周一 06:00 生成周礼金 */
    @Scheduled(cron = "0 0 6 ? * MON")
    public void weeklyRewards() {
        try {
            int count = vipService.generateWeeklyRewards();
            log.info("VIP weekly rewards generated: count={}", count);
        } catch (Exception ex) {
            log.error("VIP weekly rewards failed", ex);
        }
    }

    /** 每月1日 06:30 生成月礼金 */
    @Scheduled(cron = "0 30 6 1 * ?")
    public void monthlyRewards() {
        try {
            int count = vipService.generateMonthlyRewards();
            log.info("VIP monthly rewards generated: count={}", count);
        } catch (Exception ex) {
            log.error("VIP monthly rewards failed", ex);
        }
    }

    /** 每日 07:00 生日礼金 */
    @Scheduled(cron = "0 0 7 * * ?")
    public void birthdayRewards() {
        try {
            int count = vipService.generateBirthdayRewards();
            log.info("VIP birthday rewards generated: count={}", count);
        } catch (Exception ex) {
            log.error("VIP birthday rewards failed", ex);
        }
    }

    /** 每30分钟风控扫描 */
    @Scheduled(cron = "0 */30 * * * ?")
    public void riskScan() {
        try {
            int hits = vipService.scanRisk();
            if (hits > 0) {
                log.info("VIP risk scan hits: {}", hits);
            }
        } catch (Exception ex) {
            log.error("VIP risk scan failed", ex);
        }
    }

    /** 每10分钟自动发放已领取礼金 */
    @Scheduled(cron = "0 */10 * * * ?")
    public void autoIssue() {
        try {
            int issued = vipService.autoIssuePending();
            if (issued > 0) {
                log.info("VIP auto issue: issued={}", issued);
            }
        } catch (Exception ex) {
            log.error("VIP auto issue failed", ex);
        }
    }
}
