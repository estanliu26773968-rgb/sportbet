package com.sportbet.casino.blackjack.service;

import com.sportbet.casino.blackjack.domain.entity.BlackjackOrder;
import com.sportbet.casino.blackjack.domain.enums.BjOrderStatus;
import com.sportbet.casino.blackjack.engine.BlackjackRulesEngine;
import com.sportbet.casino.blackjack.engine.model.HandState;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import org.springframework.stereotype.Component;

@Component
public class BlackjackStateMachine {

    private final BlackjackRulesEngine rulesEngine;

    public BlackjackStateMachine(BlackjackRulesEngine rulesEngine) {
        this.rulesEngine = rulesEngine;
    }

    public void assertCanAction(BlackjackOrder order) {
        if (!BjOrderStatus.PLAYING.getCode().equals(order.getStatus())) {
            throw new BizException(ResultCodeEnum.ORDER_STATUS_ERROR, "牌局不在进行中");
        }
    }

    public boolean isRoundFinished(HandState player, HandState dealer) {
        if (rulesEngine.isBust(player)) {
            return true;
        }
        if (rulesEngine.isBlackjack(player) && player.getCards().size() == 2) {
            return true;
        }
        if (player.isStood()) {
            return dealer.isStood();
        }
        return false;
    }

    public void markPlaying(BlackjackOrder order) {
        order.setStatus(BjOrderStatus.PLAYING.getCode());
    }

    public void markSettling(BlackjackOrder order) {
        order.setStatus(BjOrderStatus.SETTLING.getCode());
    }

    public void markSettled(BlackjackOrder order) {
        order.setStatus(BjOrderStatus.SETTLED.getCode());
    }

    public void markCancelled(BlackjackOrder order) {
        order.setStatus(BjOrderStatus.CANCELLED.getCode());
    }
}
