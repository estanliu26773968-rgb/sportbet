package com.sportbet.sportsbook.websocket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.sportsbook.websocket.model.MatchUpdatePayload;
import com.sportbet.sportsbook.websocket.model.OddsUpdatePayload;
import com.sportbet.sportsbook.websocket.model.WsMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class OddsPushService {

    private final ObjectMapper objectMapper;

    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

    public void register(WebSocketSession session) {
        sessions.add(session);
        log.info("Odds WS connected, session={}, active={}", session.getId(), sessions.size());
    }

    public void unregister(WebSocketSession session) {
        sessions.remove(session);
        log.info("Odds WS disconnected, session={}, active={}", session.getId(), sessions.size());
    }

    public int activeConnections() {
        return sessions.size();
    }

    public void pushOddsUpdate(OddsUpdatePayload payload) {
        broadcast(new WsMessage<>("ODDS_UPDATE", payload));
    }

    public void pushMatchUpdate(MatchUpdatePayload payload) {
        broadcast(new WsMessage<>("MATCH_UPDATE", payload));
    }

    public String toJson(Object message) throws JsonProcessingException {
        return objectMapper.writeValueAsString(message);
    }

    public void broadcast(Object message) {
        String json;
        try {
            json = toJson(message);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize WS message", e);
            return;
        }

        TextMessage textMessage = new TextMessage(json);
        for (WebSocketSession session : sessions) {
            if (!session.isOpen()) {
                sessions.remove(session);
                continue;
            }
            try {
                synchronized (session) {
                    session.sendMessage(textMessage);
                }
            } catch (IOException e) {
                log.warn("Failed to send WS message to session {}", session.getId(), e);
                sessions.remove(session);
            }
        }
    }
}
