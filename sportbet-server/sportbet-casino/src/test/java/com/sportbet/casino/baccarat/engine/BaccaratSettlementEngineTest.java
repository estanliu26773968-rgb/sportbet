package com.sportbet.casino.baccarat.engine;

import com.sportbet.casino.baccarat.dto.BaccaratBetAreaDTO;
import com.sportbet.casino.baccarat.enums.BaccaratBetArea;
import com.sportbet.casino.baccarat.enums.BaccaratSettleResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaccaratSettlementEngineTest {

    @Test
    void bankerWin_mainBetPays() {
        var deal = deal("BANKER", 7, 5, false, false, false, false, false, 2, 2);
        var payout = BaccaratSettlementEngine.calcAreaPayout("BANKER", bd("100"), deal);
        assertEquals(0, payout.compareTo(bd("195")));
    }

    @Test
    void tiePush_bankerAndPlayerReturnStake() {
        var deal = deal("TIE", 8, 8, false, false, false, false, false, 2, 2);
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("BANKER", bd("100"), deal).compareTo(bd("100")));
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("PLAYER", bd("100"), deal).compareTo(bd("100")));
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("TIE", bd("100"), deal).compareTo(bd("900")));
    }

    @Test
    void anyPair_winsWhenEitherPair() {
        var deal = deal("PLAYER", 8, 3, true, false, false, false, false, 2, 2);
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("ANY_PAIR", bd("50"), deal).compareTo(bd("300")));
    }

    @Test
    void perfectPair_requiresSameSuit() {
        var deal = deal("PLAYER", 8, 3, true, true, false, false, false, 2, 2);
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("PERFECT_PAIR", bd("20"), deal).compareTo(bd("520")));
    }

    @Test
    void luckySix_twoCardBankerSix() {
        var deal = deal("BANKER", 6, 0, false, false, true, true, false, 2, 2);
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("LUCKY_6", bd("100"), deal).compareTo(bd("1300")));
    }

    @Test
    void luckySix_threeCardBankerSix() {
        var deal = deal("BANKER", 6, 0, false, false, true, false, false, 3, 2);
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("LUCKY_6", bd("100"), deal).compareTo(bd("2100")));
    }

    @Test
    void superSix_onlyTwoCardBankerSix() {
        var deal = deal("BANKER", 6, 0, false, false, true, true, false, 2, 2);
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("SUPER_6", bd("100"), deal).compareTo(bd("1600")));
        var threeCard = deal("BANKER", 6, 0, false, false, true, false, false, 3, 2);
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("SUPER_6", bd("100"), threeCard).compareTo(bd("0")));
    }

    @Test
    void pandaEight_playerWinsWithEightOnThreeCards() {
        var deal = deal("PLAYER", 2, 8, false, false, false, false, true, 2, 3);
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("PANDA_8", bd("40"), deal).compareTo(bd("1040")));
    }

    @Test
    void dragonBonus_marginNine() {
        var deal = deal("BANKER", 9, 0, false, false, false, false, false, 4, 3);
        assertEquals(0, BaccaratSettlementEngine.calcAreaPayout("DRAGON_BONUS", bd("10"), deal).compareTo(bd("310")));
    }

    @Test
    void settleOrder_mixedAreasProducesDetails() {
        var deal = deal("TIE", 8, 8, true, false, false, false, false, 2, 2);
        var areas = List.of(
                area("BANKER", "100"),
                area("TIE", "50"),
                area("ANY_PAIR", "20")
        );
        var summary = BaccaratSettlementEngine.settleOrder(areas, deal);
        assertEquals(BaccaratSettleResult.WIN, summary.resultType());
        assertEquals(3, summary.areaDetails().size());
        assertTrue(summary.areaDetails().stream().anyMatch(d -> "ANY_PAIR".equals(d.area()) && d.hit()));
    }

    private static BaccaratBetAreaDTO area(String code, String amount) {
        var dto = new BaccaratBetAreaDTO();
        dto.setArea(code);
        dto.setAmount(new BigDecimal(amount));
        return dto;
    }

    private static BigDecimal bd(String v) {
        return new BigDecimal(v).setScale(4);
    }

    private static BaccaratRulesEngine.DealResult deal(String result, int bankerPoint, int playerPoint,
                                                         boolean bankerPair, boolean perfectPair,
                                                         boolean luckySix, boolean superSix, boolean pandaEight,
                                                         int bankerCards, int playerCards) {
        return BaccaratRulesEngine.DealResult.builder()
                .result(result)
                .bankerPoint(bankerPoint)
                .playerPoint(playerPoint)
                .bankerPair(bankerPair)
                .playerPair(bankerPair)
                .perfectPair(perfectPair)
                .luckySix(luckySix)
                .superSix(superSix)
                .pandaEight(pandaEight)
                .bankerCards(cardList(bankerCards))
                .playerCards(cardList(playerCards))
                .build();
    }

    private static List<BaccaratRulesEngine.PlayingCard> cardList(int size) {
        return java.util.stream.IntStream.range(0, size)
                .mapToObj(i -> new BaccaratRulesEngine.PlayingCard("S", "A", 1))
                .toList();
    }
}
