package com.sportbet.sportsbook.config;

import com.sportbet.sportsbook.properties.MatchSchedulerProperties;
import com.sportbet.sportsbook.properties.SportsbookProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({SportsbookProperties.class, MatchSchedulerProperties.class})
public class SportsbookConfig {
}
