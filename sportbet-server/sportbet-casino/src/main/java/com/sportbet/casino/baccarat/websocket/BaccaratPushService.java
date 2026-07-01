package com.sportbet.casino.baccarat.websocket;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.baccarat.entity.BaccaratRound;
import com.sportbet.casino.baccarat.vo.BaccaratRoundVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class BaccaratPushService {

    private final ObjectMapper objectMapper;

    private final Map<Long, Set<WebSocketSession>> tableSessions = new ConcurrentHashMap<>();

    public void register(Long tableId, WebSocketSession session) {
        tableSessions.computeIfAbsent(tableId, key -> ConcurrentHashMap.newKeySet()).add(session);
        log.info("Baccarat WS connected, tableId={}, session={}", tableId, session.getId());
    }

    public void unregister(Long tableId, WebSocketSession session) {
        Set<WebSocketSession> sessions = tableSessions.get(tableId);
        if (sessions != null) {
            sessions.remove(session);
        }
    }

    public void pushRoundUpdate(Long tableId, BaccaratRoundVO round) {
        broadcast(tableId, new WsMessage<>("ROUND_UPDATE", round));
    }

    public void pushCountdown(Long tableId, BaccaratRoundVO round) {
        broadcast(tableId, new WsMessage<>("COUNTDOWN", round));
    }

    public void pushBettingClosed(Long tableId, BaccaratRoundVO round) {
        broadcast(tableId, new WsMessage<>("BETTING_CLOSED", round));
    }

    public void pushCardDealt(Long tableId, BaccaratRound round) {
        broadcast(tableId, new WsMessage<>("CARD_DEALT", toRoundPayload(round)));
    }

    public void pushResult(Long tableId, BaccaratRound round) {
        broadcast(tableId, new WsMessage<>("RESULT", toRoundPayload(round)));
    }

    public String toJson(Object message) throws JsonProcessingException {
        return objectMapper.writeValueAsString(message);
    }

    private BaccaratRoundVO toRoundPayload(BaccaratRound round) {
        Integer countdown = null;
        if (round.getCountdownEndAt() != null) {
            String status = round.getStatus();
            if ("BETTING".equals(status) || "CLOSING".equals(status) || "COMPLETE".equals(status)) {
                long seconds = Duration.between(LocalDateTime.now(), round.getCountdownEndAt()).getSeconds();
                countdown = (int) Math.max(0, seconds);
            }
        }
        return BaccaratRoundVO.builder()
                .roundId(round.getId())
                .tableId(round.getTableId())
                .roundNo(round.getRoundNo())
                .status(round.getStatus())
                .countdownSeconds(countdown)
                .bankerPoint(round.getBankerPoint())
                .playerPoint(round.getPlayerPoint())
                .result(round.getResult())
                .bankerPair(round.getBankerPair() != null && round.getBankerPair() == 1)
                .playerPair(round.getPlayerPair() != null && round.getPlayerPair() == 1)
                .luckySix(round.getLuckySix() != null && round.getLuckySix() == 1)
                .build();
    }

    private void broadcast(Long tableId, Object message) {
        Set<WebSocketSession> sessions = tableSessions.get(tableId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        String json;
        try {
            json = toJson(message);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize baccarat WS message", e);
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
                log.warn("Failed to send baccarat WS message to session {}", session.getId(), e);
                sessions.remove(session);
            }
        }
    }
}
