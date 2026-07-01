package com.sportbet.casino.baccarat.engine;

import com.sportbet.casino.baccarat.enums.BaccaratBetArea;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class BaccaratOddsTable {

    /** Total-return multipliers (stake included). */
    private static final Map<BaccaratBetArea, BigDecimal> BASE_ODDS;

    static {
        EnumMap<BaccaratBetArea, BigDecimal> map = new EnumMap<>(BaccaratBetArea.class);
        map.put(BaccaratBetArea.BANKER, new BigDecimal("1.95"));
        map.put(BaccaratBetArea.PLAYER, new BigDecimal("2.00"));
        map.put(BaccaratBetArea.TIE, new BigDecimal("9.00"));
        map.put(BaccaratBetArea.BANKER_PAIR, new BigDecimal("12.00"));
        map.put(BaccaratBetArea.PLAYER_PAIR, new BigDecimal("12.00"));
        map.put(BaccaratBetArea.ANY_PAIR, new BigDecimal("6.00"));
        map.put(BaccaratBetArea.PERFECT_PAIR, new BigDecimal("26.00"));
        map.put(BaccaratBetArea.LUCKY_6, new BigDecimal("13.00"));
        map.put(BaccaratBetArea.SUPER_6, new BigDecimal("16.00"));
        map.put(BaccaratBetArea.PANDA_8, new BigDecimal("26.00"));
        map.put(BaccaratBetArea.DRAGON_BONUS, new BigDecimal("2.00"));
        BASE_ODDS = Collections.unmodifiableMap(map);
    }

    private BaccaratOddsTable() {
    }

    public static BigDecimal getOdds(BaccaratBetArea area) {
        return BASE_ODDS.getOrDefault(area, BigDecimal.ZERO);
    }

    public static BigDecimal getOdds(String areaCode) {
        return getOdds(BaccaratBetArea.fromCode(areaCode));
    }

    public static Map<BaccaratBetArea, BigDecimal> allOdds() {
        return BASE_ODDS;
    }

    /** Profit odds label for UI, e.g. 0.95 for banker. */
    public static String profitOddsHint(BaccaratBetArea area) {
        BigDecimal total = getOdds(area);
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            return "0";
        }
        if (area == BaccaratBetArea.DRAGON_BONUS) {
            return "1-30";
        }
        if (area == BaccaratBetArea.LUCKY_6) {
            return "12/20";
        }
        return total.subtract(BigDecimal.ONE).stripTrailingZeros().toPlainString();
    }

    public static Map<String, Object> toPublicMap() {
        Map<String, Object> result = new LinkedHashMap<>();
        for (BaccaratBetArea area : BaccaratBetArea.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("area", area.getCode());
            item.put("areaDesc", area.getDesc());
            item.put("totalReturnMultiplier", getOdds(area));
            item.put("profitOddsHint", profitOddsHint(area));
            result.put(area.getCode(), item);
        }
        return result;
    }

    public static BigDecimal luckySixMultiplier(BaccaratRulesEngine.DealResult deal) {
        if (!BaccaratBetArea.BANKER.getCode().equals(deal.getResult()) || deal.getBankerPoint() != 6) {
            return BigDecimal.ZERO;
        }
        int cards = deal.getBankerCards() != null ? deal.getBankerCards().size() : 0;
        if (cards == 2) {
            return new BigDecimal("13.00");
        }
        if (cards == 3) {
            return new BigDecimal("21.00");
        }
        return BigDecimal.ZERO;
    }

    public static BigDecimal dragonBonusMultiplier(BaccaratRulesEngine.DealResult deal) {
        if (BaccaratBetArea.TIE.getCode().equals(deal.getResult())) {
            return BigDecimal.ZERO;
        }
        boolean bankerWins = BaccaratBetArea.BANKER.getCode().equals(deal.getResult());
        ListHolder holder = bankerWins
                ? new ListHolder(deal.getBankerCards(), deal.getBankerPoint())
                : new ListHolder(deal.getPlayerCards(), deal.getPlayerPoint());
        int margin = bankerWins
                ? deal.getBankerPoint() - deal.getPlayerPoint()
                : deal.getPlayerPoint() - deal.getBankerPoint();
        if (BaccaratRulesEngine.isNatural(holder.cards(), holder.point())) {
            return new BigDecimal("2.00");
        }
        return switch (margin) {
            case 9 -> new BigDecimal("31.00");
            case 8 -> new BigDecimal("11.00");
            case 7 -> new BigDecimal("7.00");
            case 6 -> new BigDecimal("5.00");
            case 5 -> new BigDecimal("3.00");
            case 4 -> new BigDecimal("2.00");
            default -> BigDecimal.ZERO;
        };
    }

    private record ListHolder(java.util.List<BaccaratRulesEngine.PlayingCard> cards, int point) {
    }
}
