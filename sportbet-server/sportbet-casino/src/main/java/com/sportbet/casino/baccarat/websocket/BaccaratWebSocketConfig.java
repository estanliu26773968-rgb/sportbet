package com.sportbet.casino.baccarat.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class BaccaratWebSocketConfig implements WebSocketConfigurer {

    private final BaccaratWebSocketHandler baccaratWebSocketHandler;

    public BaccaratWebSocketConfig(BaccaratWebSocketHandler baccaratWebSocketHandler) {
        this.baccaratWebSocketHandler = baccaratWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(baccaratWebSocketHandler, "/ws/baccarat")
                .setAllowedOrigins("*");
    }
}
