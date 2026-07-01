package com.sportbet.lottery.config;

import com.sportbet.lottery.properties.LotteryProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(LotteryProperties.class)
public class LotteryConfig {
}
