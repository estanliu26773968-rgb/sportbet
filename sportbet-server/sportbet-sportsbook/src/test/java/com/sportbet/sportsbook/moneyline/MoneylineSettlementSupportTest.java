package com.sportbet.sportsbook.moneyline;

import com.sportbet.sportsbook.domain.entity.BetDetail;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.enums.DetailResult;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoneylineSettlementSupportTest {

    @Test
    void homeWin_homeSelectionWins() {
        MatchInfo match = finishedMatch(2, 1);
        BetDetail detail = moneylineDetail("MONEYLINE", "HOME");
        assertEquals(DetailResult.WIN.getCode(), MoneylineSettlementSupport.evaluateDetail(match, detail));
    }

    @Test
    void draw_twoWayMoneylineVoid() {
        MatchInfo match = finishedMatch(1, 1);
        BetDetail detail = moneylineDetail("MONEYLINE", "HOME");
        assertEquals(DetailResult.VOID.getCode(), MoneylineSettlementSupport.evaluateDetail(match, detail));
    }

    @Test
    void cancelled_matchVoid() {
        MatchInfo match = new MatchInfo();
        match.setMatchStatus(MatchStatus.CANCELLED.getCode());
        BetDetail detail = moneylineDetail("MONEYLINE", "HOME");
        assertEquals(DetailResult.VOID.getCode(), MoneylineSettlementSupport.evaluateDetail(match, detail));
    }

    private MatchInfo finishedMatch(int home, int away) {
        MatchInfo match = new MatchInfo();
        match.setMatchStatus(MatchStatus.FINISHED.getCode());
        match.setHomeScore(home);
        match.setAwayScore(away);
        return match;
    }

    private BetDetail moneylineDetail(String marketType, String selection) {
        BetDetail detail = new BetDetail();
        detail.setMarketType(marketType);
        detail.setSelection(selection);
        return detail;
    }
}
