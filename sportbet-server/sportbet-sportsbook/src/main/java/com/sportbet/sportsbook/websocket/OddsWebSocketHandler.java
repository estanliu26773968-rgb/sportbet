package com.sportbet.sportsbook.websocket;

import com.sportbet.sportsbook.websocket.model.MatchDTO;
import com.sportbet.sportsbook.websocket.model.MatchUpdatePayload;
import com.sportbet.sportsbook.websocket.model.OddsDTO;
import com.sportbet.sportsbook.websocket.model.OddsUpdatePayload;
import com.sportbet.sportsbook.websocket.model.WsMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
@RequiredArgsConstructor
public class OddsWebSocketHandler extends TextWebSocketHandler {

    private final OddsPushService oddsPushService;
    private final OddsSimulatorService oddsSimulatorService;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        oddsPushService.register(session);
        pushSnapshot(session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        oddsPushService.unregister(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // 演示端点：客户端无需发送指令，忽略上行消息
    }

    private void pushSnapshot(WebSocketSession session) throws Exception {
        for (MatchDTO match : oddsSimulatorService.snapshotMatches()) {
            WsMessage<MatchUpdatePayload> message = new WsMessage<>("MATCH_UPDATE",
                    MatchUpdatePayload.builder()
                            .matchId(match.getMatchId())
                            .matchStatus(match.getMatchStatus())
                            .homeScore(match.getHomeScore())
                            .awayScore(match.getAwayScore())
                            .build());
            session.sendMessage(new TextMessage(oddsPushService.toJson(message)));
        }

        for (OddsDTO odds : oddsSimulatorService.snapshotOdds()) {
            WsMessage<OddsUpdatePayload> message = new WsMessage<>("ODDS_UPDATE",
                    OddsUpdatePayload.builder()
                            .matchId(odds.getMatchId())
                            .oddsId(odds.getOddsId())
                            .market(odds.getMarket())
                            .selection(odds.getSelection())
                            .odds(odds.getOdds())
                            .prevOdds(odds.getOdds())
                            .status(odds.getStatus())
                            .version(odds.getVersion())
                            .build());
            session.sendMessage(new TextMessage(oddsPushService.toJson(message)));
        }
    }
}
