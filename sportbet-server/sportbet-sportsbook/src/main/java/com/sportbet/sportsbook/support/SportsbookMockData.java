package com.sportbet.sportsbook.support;

import com.sportbet.sportsbook.domain.enums.BetType;
import com.sportbet.sportsbook.domain.enums.MarketType;
import com.sportbet.sportsbook.domain.enums.SelectionType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Canonical dev/test sportsbook fixtures shared by REST seeding and WebSocket simulator.
 */
public final class SportsbookMockData {

    public static final String BET_TYPE = BetType.PRE_MATCH.getCode();
    public static final int DEFAULT_VERSION = 1;

    private static final String[][] TEAMS = {
            {"曼联", "利物浦"},
            {"皇马", "巴萨"},
            {"拜仁", "多特"},
            {"尤文", "国米"},
            {"巴黎", "马赛"},
            {"湖人", "勇士"},
            {"凯尔特人", "热火"},
            {"雄鹿", "尼克斯"}
    };

    private static final String[] LEAGUES = {"英超", "西甲", "德甲", "意甲", "法甲", "NBA", "NBA", "NBA"};

    private static final String[] SPORT_TYPES = {
            "FOOTBALL", "FOOTBALL", "FOOTBALL", "FOOTBALL", "FOOTBALL",
            "BASKETBALL", "BASKETBALL", "BASKETBALL"
    };

    private static final long[] MATCH_IDS = {
            50_001L, 50_002L, 50_003L, 50_004L, 50_005L, 10_001L, 10_002L, 10_003L
    };

    private static final BigDecimal[][] ODDS_VALUES = {
            {bd("2.15"), bd("3.20"), bd("3.50")},
            {bd("2.40"), bd("3.10"), bd("2.90")},
            {bd("1.85"), bd("3.50"), bd("4.20")},
            {bd("2.20"), bd("3.00"), bd("3.40")},
            {bd("1.95"), bd("3.30"), bd("3.80")},
            {bd("1.72"), bd("3.80"), bd("2.15")},
            {bd("1.65"), bd("4.00"), bd("2.30")},
            {bd("1.88"), bd("3.60"), bd("2.05")}
    };

    private static final BigDecimal[][] HANDICAP_ODDS = {
            {bd("1.92"), bd("1.93")},
            {bd("1.90"), bd("1.94")},
            {bd("1.88"), bd("1.96")},
            {bd("1.91"), bd("1.92")},
            {bd("1.89"), bd("1.95")},
            {bd("1.87"), bd("1.93")},
            {bd("1.86"), bd("1.94")},
            {bd("1.88"), bd("1.92")}
    };

    private static final BigDecimal[][] TOTAL_ODDS = {
            {bd("1.85"), bd("1.95")},
            {bd("1.84"), bd("1.96")},
            {bd("1.86"), bd("1.94")},
            {bd("1.83"), bd("1.97")},
            {bd("1.87"), bd("1.93")},
            {bd("1.88"), bd("1.88")},
            {bd("1.87"), bd("1.89")},
            {bd("1.86"), bd("1.90")}
    };

    private SportsbookMockData() {
    }

    public static long resolveOddsId(long matchId, int index) {
        return matchId == 50_001L ? matchId + index : matchId * 10L + index;
    }

    public static long resolveHandicapOddsId(long matchId, int index) {
        return matchId == 50_001L ? matchId + 3L + index : matchId * 10L + 3L + index;
    }

    public static long resolveOverUnderOddsId(long matchId, int index) {
        return matchId == 50_001L ? matchId + 5L + index : matchId * 10L + 5L + index;
    }

    /** LIVE odds ids for 1X2: matchId + 1000 + selection index (e.g. 51001 for match 50001 HOME). */
    public static long resolveLiveOddsId(long matchId, int index) {
        return matchId + 1_000 + index;
    }

    /** LIVE odds ids for handicap / totals: prematch odds id + 10000. */
    public static long resolveLiveOddsIdFromPreMatch(long preMatchOddsId) {
        return preMatchOddsId + 10_000L;
    }

    public static List<MockMatch> allMatches() {
        List<MockMatch> matches = new ArrayList<>(MATCH_IDS.length);
        for (int i = 0; i < MATCH_IDS.length; i++) {
            long matchId = MATCH_IDS[i];
            boolean basketball = "BASKETBALL".equals(SPORT_TYPES[i]);
            BigDecimal handicapLine = basketball ? bd("-5.5") : bd("-0.5");
            BigDecimal totalLine = basketball ? bd("220.5") : bd("2.5");

            List<MockOdds> odds = new ArrayList<>();
            odds.add(new MockOdds(resolveOddsId(matchId, 0), matchId, MarketType.ONE_X_TWO.getCode(),
                    SelectionType.HOME.getCode(), null, ODDS_VALUES[i][0], DEFAULT_VERSION));
            odds.add(new MockOdds(resolveOddsId(matchId, 1), matchId, MarketType.ONE_X_TWO.getCode(),
                    SelectionType.DRAW.getCode(), null, ODDS_VALUES[i][1], DEFAULT_VERSION));
            odds.add(new MockOdds(resolveOddsId(matchId, 2), matchId, MarketType.ONE_X_TWO.getCode(),
                    SelectionType.AWAY.getCode(), null, ODDS_VALUES[i][2], DEFAULT_VERSION));
            odds.add(new MockOdds(resolveHandicapOddsId(matchId, 0), matchId, MarketType.HANDICAP.getCode(),
                    SelectionType.HOME.getCode(), handicapLine, HANDICAP_ODDS[i][0], DEFAULT_VERSION));
            odds.add(new MockOdds(resolveHandicapOddsId(matchId, 1), matchId, MarketType.HANDICAP.getCode(),
                    SelectionType.AWAY.getCode(), handicapLine.negate(), HANDICAP_ODDS[i][1], DEFAULT_VERSION));
            odds.add(new MockOdds(resolveOverUnderOddsId(matchId, 0), matchId, MarketType.OVER_UNDER.getCode(),
                    SelectionType.OVER.getCode(), totalLine, TOTAL_ODDS[i][0], DEFAULT_VERSION));
            odds.add(new MockOdds(resolveOverUnderOddsId(matchId, 1), matchId, MarketType.OVER_UNDER.getCode(),
                    SelectionType.UNDER.getCode(), totalLine, TOTAL_ODDS[i][1], DEFAULT_VERSION));

            matches.add(new MockMatch(
                    matchId,
                    "EXT-" + matchId,
                    SPORT_TYPES[i],
                    LEAGUES[i],
                    TEAMS[i][0],
                    TEAMS[i][1],
                    Collections.unmodifiableList(odds)
            ));
        }
        return Collections.unmodifiableList(matches);
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    public record MockMatch(
            long matchId,
            String externalId,
            String sportType,
            String leagueName,
            String homeTeam,
            String awayTeam,
            List<MockOdds> odds
    ) {
    }

    public record MockOdds(
            long oddsId,
            long matchId,
            String marketType,
            String selection,
            BigDecimal handicap,
            BigDecimal odds,
            int version
    ) {
    }
}
