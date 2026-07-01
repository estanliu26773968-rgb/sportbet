package com.sportbet.operation.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sportbet.operation.domain.entity.PromotionRewardActivity;
import com.sportbet.operation.domain.enums.PromotionRewardActivityStatus;
import com.sportbet.operation.mapper.PromotionRewardActivityMapper;
import com.sportbet.operation.service.PromotionRewardRiskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class PromotionRewardRiskScanScheduler {

    private static final Logger log = LoggerFactory.getLogger(PromotionRewardRiskScanScheduler.class);

    private final PromotionRewardActivityMapper activityMapper;
    private final PromotionRewardRiskService riskService;

    public PromotionRewardRiskScanScheduler(PromotionRewardActivityMapper activityMapper,
                                              PromotionRewardRiskService riskService) {
        this.activityMapper = activityMapper;
        this.riskService = riskService;
    }

    /** 每日凌晨3点扫描进行中活动的刷奖励风险 */
    @Scheduled(cron = "0 0 3 * * ?")
    public void scanActiveActivityRisk() {
        LocalDateTime now = LocalDateTime.now();
        List<PromotionRewardActivity> activities = activityMapper.selectList(new LambdaQueryWrapper<PromotionRewardActivity>()
                .eq(PromotionRewardActivity::getStatus, PromotionRewardActivityStatus.ENABLED.getCode())
                .le(PromotionRewardActivity::getStartTime, now)
                .ge(PromotionRewardActivity::getEndTime, now));
        for (PromotionRewardActivity activity : activities) {
            try {
                riskService.scanActivityRisk(activity.getId());
                log.info("Promotion reward risk scan done: activityId={}, name={}", activity.getId(), activity.getActivityName());
            } catch (Exception ex) {
                log.error("Promotion reward risk scan failed: activityId={}", activity.getId(), ex);
            }
        }
    }
}
