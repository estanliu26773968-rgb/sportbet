package com.sportbet.agent.commission.scheduler;

import com.sportbet.agent.commission.domain.entity.AgentCommissionConfigEntity;
import com.sportbet.agent.commission.domain.enums.CommissionSettleCycle;
import com.sportbet.agent.commission.mapper.AgentCommissionConfigMapper;
import com.sportbet.agent.commission.service.AgentCommissionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class AgentCommissionSettleScheduler {

    private static final Logger log = LoggerFactory.getLogger(AgentCommissionSettleScheduler.class);

    private final AgentCommissionService commissionService;
    private final AgentCommissionConfigMapper configMapper;

    public AgentCommissionSettleScheduler(AgentCommissionService commissionService,
                                           AgentCommissionConfigMapper configMapper) {
        this.commissionService = commissionService;
        this.configMapper = configMapper;
    }

    /** 每日 02:00 按配置周期结算佣金 */
    @Scheduled(cron = "0 0 2 * * ?")
    public void dailySettlement() {
        runSettlement(CommissionSettleCycle.DAILY.getCode());
    }

    /** 每周一 02:30 周结算 */
    @Scheduled(cron = "0 30 2 ? * MON")
    public void weeklySettlement() {
        AgentCommissionConfigEntity config = activeConfig();
        if (config != null && CommissionSettleCycle.WEEKLY.getCode().equals(config.getSettleCycle())) {
            runSettlement(CommissionSettleCycle.WEEKLY.getCode());
        }
    }

    /** 每月1日 03:00 月结算 */
    @Scheduled(cron = "0 0 3 1 * ?")
    public void monthlySettlement() {
        AgentCommissionConfigEntity config = activeConfig();
        if (config != null && CommissionSettleCycle.MONTHLY.getCode().equals(config.getSettleCycle())) {
            runSettlement(CommissionSettleCycle.MONTHLY.getCode());
        }
    }

    /** 每10分钟自动发放已审核佣金 */
    @Scheduled(cron = "0 */10 * * * ?")
    public void autoIssue() {
        try {
            int issued = commissionService.autoIssuePending();
            if (issued > 0) {
                log.info("Agent commission auto issue: issued={}", issued);
            }
        } catch (Exception ex) {
            log.error("Agent commission auto issue failed", ex);
        }
    }

    private void runSettlement(String cycle) {
        try {
            int created = commissionService.runPeriodSettlement(cycle);
            log.info("Agent commission settlement done: cycle={}, date={}, created={}", cycle, LocalDate.now(), created);
        } catch (Exception ex) {
            log.error("Agent commission settlement failed: cycle={}", cycle, ex);
        }
    }

    private AgentCommissionConfigEntity activeConfig() {
        return configMapper.selectOne(new LambdaQueryWrapper<AgentCommissionConfigEntity>()
                .eq(AgentCommissionConfigEntity::getStatus, "ENABLED")
                .orderByDesc(AgentCommissionConfigEntity::getEffectiveTime)
                .last("LIMIT 1"));
    }
}
