package com.sportbet.risk.exposure.scheduler;

import com.sportbet.risk.exposure.domain.entity.ExposureReservationEntity;
import com.sportbet.risk.exposure.mapper.ExposureReservationMapper;
import com.sportbet.risk.exposure.service.RiskExposureService;
import com.sportbet.risk.exposure.support.RiskRedisLockUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class ExposureScheduler {

    private static final String LOCK_KEY = "exposure:scheduler:ttl-release";
    private static final int BATCH_SIZE = 100;

    private final ExposureReservationMapper reservationMapper;
    private final RiskExposureService riskExposureService;
    private final RiskRedisLockUtil redisLockUtil;

    public ExposureScheduler(ExposureReservationMapper reservationMapper,
                             RiskExposureService riskExposureService,
                             RiskRedisLockUtil redisLockUtil) {
        this.reservationMapper = reservationMapper;
        this.riskExposureService = riskExposureService;
        this.redisLockUtil = redisLockUtil;
    }

    /**
     * Scan RESERVED reservations older than 5 minutes and auto-release.
     */
    @Scheduled(cron = "0 */1 * * * ?")
    public void releaseExpiredReservations() {
        String token = redisLockUtil.tryLock(LOCK_KEY, 55);
        if (token == null) {
            return;
        }
        try {
            List<ExposureReservationEntity> expired = reservationMapper.selectExpiredReserved(BATCH_SIZE);
            if (expired.isEmpty()) {
                return;
            }
            log.info("[EXPOSURE] scheduler releasing {} expired RESERVED rows", expired.size());
            for (ExposureReservationEntity row : expired) {
                try {
                    riskExposureService.releaseExposure(row.getReservationNo(), "TTL_EXPIRED");
                } catch (Exception ex) {
                    log.warn("[EXPOSURE] scheduler release failed reservationNo={}", row.getReservationNo(), ex);
                }
            }
        } finally {
            redisLockUtil.unlock(LOCK_KEY, token);
        }
    }
}
