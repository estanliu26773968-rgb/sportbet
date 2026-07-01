package com.sportbet.platform.scheduler;

import com.sportbet.platform.settlement.service.SettlementEngineService;
import com.sportbet.platform.tenant.service.TenantService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Slf4j
@Component
public class PlatformSettlementScheduler {

    private final SettlementEngineService settlementEngineService;
    private final TenantService tenantService;

    public PlatformSettlementScheduler(SettlementEngineService settlementEngineService,
                                       TenantService tenantService) {
        this.settlementEngineService = settlementEngineService;
        this.tenantService = tenantService;
    }

    @Scheduled(cron = "0 30 2 * * ?")
    public void settleAgentCommission() {
        runForAllTenants("AGENT");
    }

    @Scheduled(cron = "0 0 3 * * ?")
    public void settleVipReward() {
        runForAllTenants("VIP");
    }

    private void runForAllTenants(String settleType) {
        LocalDate settleDate = LocalDate.now().minusDays(1);
        tenantService.listActive().forEach(tenant -> {
            try {
                settlementEngineService.runDailySettlement(tenant.getId(), settleType, settleDate);
            } catch (Exception ex) {
                log.error("Settlement failed tenant={} type={}", tenant.getId(), settleType, ex);
            }
        });
    }
}
