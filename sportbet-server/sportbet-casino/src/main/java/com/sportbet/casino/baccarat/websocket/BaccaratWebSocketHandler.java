package com.sportbet.casino.baccarat.websocket;

import com.sportbet.casino.baccarat.mapper.BaccaratTableMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
@RequiredArgsConstructor
public class BaccaratWebSocketHandler extends TextWebSocketHandler {

    private final BaccaratPushService pushService;
    private final BaccaratTableMapper tableMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Long tableId = resolveTableId(session);
        if (tableId == null) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }
        if (tableMapper.selectById(tableId) == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }
        session.getAttributes().put("tableId", tableId);
        pushService.register(tableId, session);
        session.sendMessage(new TextMessage("{\"type\":\"CONNECTED\",\"data\":{\"tableId\":" + tableId + "}}"));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long tableId = (Long) session.getAttributes().get("tableId");
        if (tableId != null) {
            pushService.unregister(tableId, session);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // read-only push endpoint
    }

    private Long resolveTableId(WebSocketSession session) {
        String query = session.getUri() != null ? session.getUri().getQuery() : null;
        if (query == null) {
            return null;
        }
        for (String part : query.split("&")) {
            if (part.startsWith("tableId=")) {
                try {
                    return Long.parseLong(part.substring("tableId=".length()));
                } catch (NumberFormatException ex) {
                    return null;
                }
            }
        }
        return null;
    }
}
