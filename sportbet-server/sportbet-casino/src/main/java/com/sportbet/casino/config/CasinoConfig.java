package com.sportbet.casino.config;

import com.sportbet.casino.blackjack.properties.BlackjackProperties;
import com.sportbet.casino.properties.CasinoProperties;
import com.sportbet.casino.dragontiger.properties.DragonTigerProperties;
import com.sportbet.casino.roulette.properties.RouletteProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({CasinoProperties.class, BlackjackProperties.class, RouletteProperties.class,
        DragonTigerProperties.class})
public class CasinoConfig {
}
