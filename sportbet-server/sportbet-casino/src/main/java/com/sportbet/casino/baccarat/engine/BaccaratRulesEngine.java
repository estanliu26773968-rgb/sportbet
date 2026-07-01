package com.sportbet.casino.baccarat.engine;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.casino.baccarat.enums.BaccaratBetArea;
import lombok.Builder;
import lombok.Data;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class BaccaratRulesEngine {

    private static final String[] SUITS = {"S", "H", "D", "C"};
    private static final String[] RANKS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "T", "J", "Q", "K"};
    private static final Random RANDOM = new SecureRandom();

    private BaccaratRulesEngine() {
    }

    public static DealResult deal() {
        List<PlayingCard> shoe = buildShoe();
        Collections.shuffle(shoe, RANDOM);

        List<PlayingCard> player = new ArrayList<>();
        List<PlayingCard> banker = new ArrayList<>();

        player.add(draw(shoe));
        banker.add(draw(shoe));
        player.add(draw(shoe));
        banker.add(draw(shoe));

        int playerPoint = handPoint(player);
        int bankerPoint = handPoint(banker);
        boolean natural = playerPoint >= 8 || bankerPoint >= 8;

        PlayingCard playerThird = null;
        if (!natural && playerPoint <= 5) {
            playerThird = draw(shoe);
            player.add(playerThird);
            playerPoint = handPoint(player);
        }

        if (!natural) {
            if (playerThird == null) {
                if (bankerPoint <= 5) {
                    banker.add(draw(shoe));
                }
            } else {
                int p3 = playerThird.getPointValue();
                if (bankerPoint <= 2) {
                    banker.add(draw(shoe));
                } else if (bankerPoint == 3 && p3 != 8) {
                    banker.add(draw(shoe));
                } else if (bankerPoint == 4 && p3 >= 2 && p3 <= 7) {
                    banker.add(draw(shoe));
                } else if (bankerPoint == 5 && p3 >= 4 && p3 <= 7) {
                    banker.add(draw(shoe));
                } else if (bankerPoint == 6 && (p3 == 6 || p3 == 7)) {
                    banker.add(draw(shoe));
                }
            }
            bankerPoint = handPoint(banker);
        }

        String result;
        if (bankerPoint > playerPoint) {
            result = BaccaratBetArea.BANKER.getCode();
        } else if (playerPoint > bankerPoint) {
            result = BaccaratBetArea.PLAYER.getCode();
        } else {
            result = BaccaratBetArea.TIE.getCode();
        }

        boolean bankerPair = isPair(banker);
        boolean playerPair = isPair(player);
        boolean perfectPair = isPerfectPair(player) || isPerfectPair(banker);
        boolean luckySix = BaccaratBetArea.BANKER.getCode().equals(result) && bankerPoint == 6;
        boolean superSix = luckySix && banker.size() == 2;
        boolean pandaEight = BaccaratBetArea.PLAYER.getCode().equals(result)
                && playerPoint == 8 && player.size() == 3;

        return DealResult.builder()
                .playerCards(player)
                .bankerCards(banker)
                .playerPoint(playerPoint)
                .bankerPoint(bankerPoint)
                .result(result)
                .bankerPair(bankerPair)
                .playerPair(playerPair)
                .perfectPair(perfectPair)
                .luckySix(luckySix)
                .superSix(superSix)
                .pandaEight(pandaEight)
                .build();
    }

    public static int handPoint(List<PlayingCard> cards) {
        int sum = 0;
        for (PlayingCard card : cards) {
            sum += card.getPointValue();
        }
        return sum % 10;
    }

    public static boolean isPair(List<PlayingCard> cards) {
        return cards.size() >= 2 && cards.get(0).getRank().equals(cards.get(1).getRank());
    }

    public static boolean isPerfectPair(List<PlayingCard> cards) {
        return cards.size() >= 2
                && cards.get(0).getRank().equals(cards.get(1).getRank())
                && cards.get(0).getSuit().equals(cards.get(1).getSuit());
    }

    public static boolean isNatural(List<PlayingCard> cards, int point) {
        return cards.size() == 2 && (point == 8 || point == 9);
    }

    public static String toCardsJson(DealResult deal, ObjectMapper objectMapper) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("player", toCardMaps(deal.getPlayerCards()));
        payload.put("banker", toCardMaps(deal.getBankerCards()));
        payload.put("playerPoint", deal.getPlayerPoint());
        payload.put("bankerPoint", deal.getBankerPoint());
        payload.put("result", deal.getResult());
        payload.put("bankerPair", deal.isBankerPair());
        payload.put("playerPair", deal.isPlayerPair());
        payload.put("perfectPair", deal.isPerfectPair());
        payload.put("anyPair", deal.isBankerPair() || deal.isPlayerPair());
        payload.put("luckySix", deal.isLuckySix());
        payload.put("superSix", deal.isSuperSix());
        payload.put("pandaEight", deal.isPandaEight());
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }

    private static List<Map<String, Object>> toCardMaps(List<PlayingCard> cards) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (PlayingCard card : cards) {
            Map<String, Object> map = new HashMap<>();
            map.put("suit", card.getSuit());
            map.put("rank", card.getRank());
            map.put("pointValue", card.getPointValue());
            list.add(map);
        }
        return list;
    }

    private static List<PlayingCard> buildShoe() {
        List<PlayingCard> shoe = new ArrayList<>(416);
        for (int deck = 0; deck < 8; deck++) {
            for (String suit : SUITS) {
                for (String rank : RANKS) {
                    shoe.add(new PlayingCard(suit, rank, pointValue(rank)));
                }
            }
        }
        return shoe;
    }

    private static PlayingCard draw(List<PlayingCard> shoe) {
        return shoe.remove(shoe.size() - 1);
    }

    private static int pointValue(String rank) {
        return switch (rank) {
            case "A" -> 1;
            case "T", "J", "Q", "K" -> 0;
            default -> Integer.parseInt(rank);
        };
    }

    @Data
    @Builder
    public static class PlayingCard {
        private String suit;
        private String rank;
        private int pointValue;
    }

    @Data
    @Builder
    public static class DealResult {
        private List<PlayingCard> playerCards;
        private List<PlayingCard> bankerCards;
        private int playerPoint;
        private int bankerPoint;
        private String result;
        private boolean bankerPair;
        private boolean playerPair;
        private boolean perfectPair;
        private boolean luckySix;
        private boolean superSix;
        private boolean pandaEight;
    }
}
