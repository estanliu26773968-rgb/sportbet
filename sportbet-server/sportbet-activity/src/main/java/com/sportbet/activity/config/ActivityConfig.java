package com.sportbet.activity.config;

import com.sportbet.activity.properties.ActivityProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ActivityProperties.class)
public class ActivityConfig {
}
