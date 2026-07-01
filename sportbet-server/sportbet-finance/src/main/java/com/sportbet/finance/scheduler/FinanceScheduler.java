package com.sportbet.finance.scheduler;

import com.sportbet.finance.service.FinanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Component
public class FinanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(FinanceScheduler.class);
    private final FinanceService financeService;

    public FinanceScheduler(FinanceService financeService) {
        this.financeService = financeService;
    }

    /** 每日凌晨 00:30 生成昨日财务日报 */
    @Scheduled(cron = "0 30 0 * * ?")
    public void dailyReport() {
        try {
            LocalDate yesterday = LocalDate.now().minusDays(1);
            int created = financeService.generateDailyReport(yesterday);
            log.info("Finance daily report: date={}, created={}", yesterday, created);
        } catch (Exception ex) {
            log.error("Finance daily report failed", ex);
        }
    }

    /** 每月1日 01:00 生成上月财务月报 */
    @Scheduled(cron = "0 0 1 1 * ?")
    public void monthlyReport() {
        try {
            String month = LocalDate.now().minusMonths(1).format(DateTimeFormatter.ofPattern("yyyy-MM"));
            int created = financeService.generateMonthlyReport(month);
            log.info("Finance monthly report: month={}, created={}", month, created);
        } catch (Exception ex) {
            log.error("Finance monthly report failed", ex);
        }
    }

    /** 每10分钟扫描大额交易 */
    @Scheduled(cron = "0 */10 * * * ?")
    public void largeTransactionScan() {
        try {
            int hits = financeService.scanLargeTransactions();
            if (hits > 0) log.info("Finance large transaction scan: hits={}", hits);
        } catch (Exception ex) {
            log.error("Finance large transaction scan failed", ex);
        }
    }

    /** 每5分钟风控资金监控 + 订单同步 */
    @Scheduled(cron = "0 */5 * * * ?")
    public void riskMonitor() {
        try {
            int syncedR = financeService.syncRechargeAudits();
            int syncedW = financeService.syncWithdrawAudits();
            int riskHits = financeService.scanRiskFunds();
            if (syncedR > 0 || syncedW > 0 || riskHits > 0) {
                log.info("Finance risk monitor: recharge={}, withdraw={}, risks={}", syncedR, syncedW, riskHits);
            }
        } catch (Exception ex) {
            log.error("Finance risk monitor failed", ex);
        }
    }
}
