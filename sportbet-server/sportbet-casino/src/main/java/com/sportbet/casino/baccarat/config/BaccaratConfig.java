package com.sportbet.casino.baccarat.config;

import com.sportbet.casino.baccarat.properties.BaccaratProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(BaccaratProperties.class)
public class BaccaratConfig {
}
