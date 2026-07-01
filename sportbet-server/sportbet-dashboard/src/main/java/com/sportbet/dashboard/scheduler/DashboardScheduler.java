package com.sportbet.dashboard.scheduler;

import com.sportbet.dashboard.domain.dto.DashboardQueryDTO;
import com.sportbet.dashboard.domain.vo.DashboardCockpitVO;
import com.sportbet.dashboard.domain.vo.DashboardFeedItemVO;
import com.sportbet.dashboard.service.DashboardService;
import com.sportbet.dashboard.support.DashboardRedisCache;
import com.sportbet.dashboard.websocket.DashboardWebSocketHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class DashboardScheduler {

    private static final Logger log = LoggerFactory.getLogger(DashboardScheduler.class);

    private final DashboardService dashboardService;
    private final DashboardWebSocketHandler webSocketHandler;
    private final DashboardRedisCache redisCache;

    public DashboardScheduler(DashboardService dashboardService,
                              DashboardWebSocketHandler webSocketHandler,
                              DashboardRedisCache redisCache) {
        this.dashboardService = dashboardService;
        this.webSocketHandler = webSocketHandler;
        this.redisCache = redisCache;
    }

    /** 每5秒刷新实时指标并 WebSocket 推送 */
    @Scheduled(fixedRate = 5000)
    public void refreshRealtime() {
        try {
            dashboardService.refreshRealtimeMetrics();
            DashboardCockpitVO cockpit = dashboardService.getCockpit(new DashboardQueryDTO());
            webSocketHandler.broadcast(cockpit);
            pushLargeTxAlerts(cockpit);
        } catch (Exception ex) {
            log.debug("Dashboard realtime refresh skipped: {}", ex.getMessage());
        }
    }

    /** 每5分钟聚合业务数据 */
    @Scheduled(cron = "0 */5 * * * ?")
    public void aggregateData() {
        try {
            dashboardService.aggregateBusinessData();
            log.debug("Dashboard business data aggregated");
        } catch (Exception ex) {
            log.error("Dashboard aggregate failed", ex);
        }
    }

    /** 每日凌晨生成快照 */
    @Scheduled(cron = "0 5 0 * * ?")
    public void dailySnapshot() {
        try {
            LocalDate yesterday = LocalDate.now().minusDays(1);
            int created = dashboardService.generateDailySnapshot(yesterday);
            log.info("Dashboard daily snapshot: date={}, created={}", yesterday, created);
        } catch (Exception ex) {
            log.error("Dashboard daily snapshot failed", ex);
        }
    }

    private void pushLargeTxAlerts(DashboardCockpitVO cockpit) {
        List<DashboardFeedItemVO> feed = redisCache.getFeed(5);
        for (DashboardFeedItemVO item : feed) {
            if (Boolean.TRUE.equals(item.getAlert())) {
                webSocketHandler.broadcastAlert(
                        "大额交易提醒",
                        item.getEventLabel() + " UID:" + item.getUserId() + " 金额:" + item.getAmount());
            }
        }
    }
}
