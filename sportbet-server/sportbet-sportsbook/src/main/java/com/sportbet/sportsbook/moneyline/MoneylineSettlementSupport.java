package com.sportbet.sportsbook.moneyline;

import com.sportbet.sportsbook.domain.entity.BetDetail;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.enums.DetailResult;
import com.sportbet.sportsbook.domain.enums.MarketType;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.domain.enums.SelectionType;

/**
 * 独赢盘结算：二项盘和局走盘退本（VOID）；三项盘 DRAW 可命中。
 */
public final class MoneylineSettlementSupport {

    private MoneylineSettlementSupport() {
    }

    public static String evaluateDetail(MatchInfo match, BetDetail detail) {
        if (match.getMatchStatus() == MatchStatus.CANCELLED.getCode()) {
            return DetailResult.VOID.getCode();
        }
        SelectionType selection = SelectionType.fromCode(detail.getSelection());
        int home = match.getHomeScore();
        int away = match.getAwayScore();

        if (home == away) {
            if (selection == SelectionType.DRAW || isDrawMarket(detail.getMarketType())) {
                return DetailResult.WIN.getCode();
            }
            return DetailResult.VOID.getCode();
        }

        SelectionType winner = home > away ? SelectionType.HOME : SelectionType.AWAY;
        return selection == winner ? DetailResult.WIN.getCode() : DetailResult.LOSE.getCode();
    }

    private static boolean isDrawMarket(String marketType) {
        return MarketType.MONEYLINE_DRAW.getCode().equalsIgnoreCase(marketType);
    }
}
