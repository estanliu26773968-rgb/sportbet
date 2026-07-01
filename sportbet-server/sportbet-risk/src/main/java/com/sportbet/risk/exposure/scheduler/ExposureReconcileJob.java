package com.sportbet.risk.exposure.scheduler;

import com.sportbet.risk.exposure.service.ExposureReconcileService;
import com.sportbet.risk.exposure.service.ProductionConsistencyService;
import com.sportbet.risk.exposure.service.impl.ExposureReconcileServiceImpl;
import com.sportbet.risk.exposure.support.RiskRedisLockUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ExposureReconcileJob {

    private static final String LOCK_KEY = "exposure:reconcile:daily";

    private final ExposureReconcileService reconcileService;
    private final ProductionConsistencyService consistencyService;
    private final RiskRedisLockUtil redisLockUtil;

    public ExposureReconcileJob(ExposureReconcileService reconcileService,
                                ProductionConsistencyService consistencyService,
                                RiskRedisLockUtil redisLockUtil) {
        this.reconcileService = reconcileService;
        this.consistencyService = consistencyService;
        this.redisLockUtil = redisLockUtil;
    }

    @Scheduled(cron = "0 0 2 * * ?")
    public void reconcileMarketExposure() {
        String token = redisLockUtil.tryLock(LOCK_KEY, 3600);
        if (token == null) {
            return;
        }
        try {
            ProductionConsistencyService.ConsistencyReport report = consistencyService.enforceInvariants(true);
            int fixed = 0;
            for (int shard = 0; shard < ExposureReconcileServiceImpl.TOTAL_SHARDS; shard++) {
                fixed += reconcileService.reconcileShard(shard, ExposureReconcileServiceImpl.TOTAL_SHARDS, true);
            }
            log.info("[EXPOSURE] daily reconcile completed, autoFixed={}, consistent={}",
                    fixed, report.allConsistent());
        } catch (Exception ex) {
            log.error("[EXPOSURE] daily reconcile failed", ex);
        } finally {
            redisLockUtil.unlock(LOCK_KEY, token);
        }
    }
}
