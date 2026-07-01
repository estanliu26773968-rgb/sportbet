package com.sportbet.activity.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "sportbet.activity")
public class ActivityProperties {

    private boolean rewardSettleImmediate = true;
    private int turnoverCacheTtlMinutes = 30;
    private Integer defaultTurnoverMultiple = 1;
}
