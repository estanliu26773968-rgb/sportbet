package com.sportbet.dashboard.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.dashboard.domain.vo.DashboardCockpitVO;
import com.sportbet.dashboard.support.DashboardRedisCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class DashboardWebSocketHandler extends TextWebSocketHandler {

    private final DashboardRedisCache redisCache;
    private final ObjectMapper objectMapper;
    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.add(session);
        pushToSession(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // ping/pong or refresh request
        if ("refresh".equals(message.getPayload())) {
            try {
                pushToSession(session);
            } catch (Exception ignored) {
            }
        }
    }

    public void broadcast(DashboardCockpitVO cockpit) {
        try {
            String json = objectMapper.writeValueAsString(Map.of(
                    "type", "DASHBOARD_UPDATE",
                    "data", cockpit,
                    "timestamp", System.currentTimeMillis()));
            TextMessage msg = new TextMessage(json);
            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    session.sendMessage(msg);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void broadcastAlert(String title, String content) {
        try {
            String json = objectMapper.writeValueAsString(Map.of(
                    "type", "ALERT",
                    "title", title,
                    "content", content,
                    "timestamp", System.currentTimeMillis()));
            TextMessage msg = new TextMessage(json);
            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    session.sendMessage(msg);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void pushToSession(WebSocketSession session) throws Exception {
        DashboardCockpitVO cockpit = redisCache.getRealtime();
        if (cockpit == null) {
            cockpit = new DashboardCockpitVO();
        }
        String json = objectMapper.writeValueAsString(Map.of(
                "type", "DASHBOARD_UPDATE",
                "data", cockpit,
                "timestamp", System.currentTimeMillis()));
        session.sendMessage(new TextMessage(json));
    }

    public int connectedCount() {
        return sessions.size();
    }
}
