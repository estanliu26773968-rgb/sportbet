package com.sportbet.sportsbook.util;

import com.sportbet.sportsbook.domain.entity.BetDetail;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.enums.DetailResult;
import com.sportbet.sportsbook.domain.enums.MarketType;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.domain.enums.SelectionType;
import com.sportbet.sportsbook.domain.enums.SettleResult;
import com.sportbet.sportsbook.moneyline.MoneylineSettlementSupport;

import java.math.BigDecimal;
import java.util.List;

public final class SettlementUtil {

    private SettlementUtil() {
    }

    public static String evaluateDetail(MatchInfo match, BetDetail detail) {
        if (match.getMatchStatus() == MatchStatus.CANCELLED.getCode()) {
            return DetailResult.VOID.getCode();
        }
        if (MarketType.isMoneylineCode(detail.getMarketType())
                || "MONEYLINE".equalsIgnoreCase(detail.getMarketType())) {
            return MoneylineSettlementSupport.evaluateDetail(match, detail);
        }
        MarketType marketType = MarketType.fromCode(detail.getMarketType());
        SelectionType selection = SelectionType.fromCode(detail.getSelection());
        return switch (marketType) {
            case ONE_X_TWO -> evaluate1X2(match.getHomeScore(), match.getAwayScore(), selection);
            case HANDICAP -> evaluateHandicap(match.getHomeScore(), match.getAwayScore(),
                    detail.getHandicap(), selection);
            case OVER_UNDER -> evaluateOverUnder(match.getHomeScore(), match.getAwayScore(),
                    detail.getHandicap(), selection);
            case MONEYLINE_HOME, MONEYLINE_AWAY, MONEYLINE_DRAW ->
                    MoneylineSettlementSupport.evaluateDetail(match, detail);
        };
    }

    public static SettleResult evaluateOrder(List<String> detailResults) {
        if (detailResults.stream().anyMatch(r -> DetailResult.VOID.getCode().equals(r))) {
            return SettleResult.VOID;
        }
        if (detailResults.stream().allMatch(r -> DetailResult.WIN.getCode().equals(r))) {
            return SettleResult.WIN;
        }
        return SettleResult.LOSE;
    }

    private static String evaluate1X2(int home, int away, SelectionType selection) {
        if (home > away) {
            return selection == SelectionType.HOME ? DetailResult.WIN.getCode() : DetailResult.LOSE.getCode();
        }
        if (home < away) {
            return selection == SelectionType.AWAY ? DetailResult.WIN.getCode() : DetailResult.LOSE.getCode();
        }
        return selection == SelectionType.DRAW ? DetailResult.WIN.getCode() : DetailResult.LOSE.getCode();
    }

    private static String evaluateHandicap(int home, int away, BigDecimal handicap, SelectionType selection) {
        BigDecimal effectiveHome = BigDecimal.valueOf(home).add(handicap == null ? BigDecimal.ZERO : handicap);
        int cmp = effectiveHome.compareTo(BigDecimal.valueOf(away));
        if (cmp > 0) {
            return selection == SelectionType.HOME ? DetailResult.WIN.getCode() : DetailResult.LOSE.getCode();
        }
        if (cmp < 0) {
            return selection == SelectionType.AWAY ? DetailResult.WIN.getCode() : DetailResult.LOSE.getCode();
        }
        return DetailResult.VOID.getCode();
    }

    private static String evaluateOverUnder(int home, int away, BigDecimal line, SelectionType selection) {
        BigDecimal total = BigDecimal.valueOf(home + away);
        BigDecimal handicap = line == null ? BigDecimal.ZERO : line;
        int cmp = total.compareTo(handicap);
        if (cmp > 0) {
            return selection == SelectionType.OVER ? DetailResult.WIN.getCode() : DetailResult.LOSE.getCode();
        }
        if (cmp < 0) {
            return selection == SelectionType.UNDER ? DetailResult.WIN.getCode() : DetailResult.LOSE.getCode();
        }
        return DetailResult.VOID.getCode();
    }
}
