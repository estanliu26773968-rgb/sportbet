package com.sportbet.slot.config;

import com.sportbet.slot.properties.SlotProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(SlotProperties.class)
public class SlotConfig {
}
