package com.sportbet.risk.metrics;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RiskMetricsScheduler {

    private final RiskExposureMetrics riskExposureMetrics;

    public RiskMetricsScheduler(RiskExposureMetrics riskExposureMetrics) {
        this.riskExposureMetrics = riskExposureMetrics;
    }

    @Scheduled(fixedRate = 30000)
    public void refreshMetrics() {
        riskExposureMetrics.refresh();
    }
}
