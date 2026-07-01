package com.sportbet.casino.baccarat.service.impl;

import com.sportbet.casino.baccarat.engine.BaccaratRulesEngine;
import com.sportbet.casino.baccarat.entity.BaccaratCardRecord;
import com.sportbet.casino.baccarat.entity.BaccaratRound;
import com.sportbet.casino.baccarat.enums.BaccaratBetArea;
import com.sportbet.casino.baccarat.mapper.BaccaratCardRecordMapper;
import com.sportbet.casino.baccarat.mapper.BaccaratRoundMapper;
import com.sportbet.casino.baccarat.service.BaccaratRoundService;
import com.sportbet.casino.baccarat.websocket.BaccaratPushService;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.common.util.SnowflakeIdGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BaccaratGameRunner {

    private final BaccaratRoundMapper roundMapper;
    private final BaccaratCardRecordMapper cardRecordMapper;
    private final BaccaratPushService pushService;
    private final SnowflakeIdGenerator snowflakeIdGenerator;
    private final ObjectMapper objectMapper;

    public BaccaratGameRunner(BaccaratRoundMapper roundMapper,
                              BaccaratCardRecordMapper cardRecordMapper,
                              BaccaratPushService pushService,
                              SnowflakeIdGenerator snowflakeIdGenerator,
                              ObjectMapper objectMapper) {
        this.roundMapper = roundMapper;
        this.cardRecordMapper = cardRecordMapper;
        this.pushService = pushService;
        this.snowflakeIdGenerator = snowflakeIdGenerator;
        this.objectMapper = objectMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaccaratRulesEngine.DealResult dealRound(BaccaratRound round) {
        BaccaratRulesEngine.DealResult deal = BaccaratRulesEngine.deal();
        persistCards(round, deal);
        round.setBankerPoint(deal.getBankerPoint());
        round.setPlayerPoint(deal.getPlayerPoint());
        round.setResult(deal.getResult());
        round.setBankerPair(deal.isBankerPair() ? 1 : 0);
        round.setPlayerPair(deal.isPlayerPair() ? 1 : 0);
        round.setLuckySix(deal.isLuckySix() ? 1 : 0);
        round.setCardsJson(BaccaratRulesEngine.toCardsJson(deal, objectMapper));
        round.setDealtAt(LocalDateTime.now());
        round.setUpdatedAt(LocalDateTime.now());
        roundMapper.updateById(round);
        pushService.pushCardDealt(round.getTableId(), round);
        pushService.pushResult(round.getTableId(), round);
        return deal;
    }

    private void persistCards(BaccaratRound round, BaccaratRulesEngine.DealResult deal) {
        persistSide(round, BaccaratBetArea.PLAYER.getCode(), deal.getPlayerCards());
        persistSide(round, BaccaratBetArea.BANKER.getCode(), deal.getBankerCards());
    }

    private void persistSide(BaccaratRound round, String side, List<BaccaratRulesEngine.PlayingCard> cards) {
        for (int i = 0; i < cards.size(); i++) {
            BaccaratRulesEngine.PlayingCard card = cards.get(i);
            BaccaratCardRecord record = new BaccaratCardRecord();
            record.setId(snowflakeIdGenerator.nextId());
            record.setTenantId(TenantContext.getTenantId());
            record.setRoundId(round.getId());
            record.setTableId(round.getTableId());
            record.setRoundNo(round.getRoundNo());
            record.setSide(side);
            record.setCardIndex(i + 1);
            record.setSuit(card.getSuit());
            record.setRank(card.getRank());
            record.setPointValue(card.getPointValue());
            record.setCreatedAt(LocalDateTime.now());
            cardRecordMapper.insert(record);
        }
    }
}
