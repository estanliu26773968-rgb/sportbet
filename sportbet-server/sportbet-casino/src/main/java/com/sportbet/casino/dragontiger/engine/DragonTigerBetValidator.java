package com.sportbet.casino.dragontiger.engine;

import com.sportbet.casino.dragontiger.engine.model.DtBetLine;
import com.sportbet.casino.dragontiger.properties.DragonTigerProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DragonTigerBetValidator {

    private final DragonTigerProperties properties;

    public DragonTigerBetValidator(DragonTigerProperties properties) {
        this.properties = properties;
    }

    public void validateLine(DtBetLine bet) {
        if (bet.getBetType() == null) {
            throw new IllegalArgumentException("玩法不能为空");
        }
        if (bet.getAmount() == null || bet.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("下注金额必须大于0");
        }
        if (bet.getAmount().compareTo(properties.getMinBet()) < 0) {
            throw new IllegalArgumentException("单注低于桌台最小限红");
        }
        if (bet.getAmount().compareTo(properties.getMaxBet()) > 0) {
            throw new IllegalArgumentException("单注超过桌台最大限红");
        }
    }

    public void validateBets(List<DtBetLine> bets) {
        if (bets == null || bets.isEmpty()) {
            throw new IllegalArgumentException("至少需要一个下注项");
        }
        BigDecimal total = BigDecimal.ZERO;
        for (DtBetLine bet : bets) {
            validateLine(bet);
            total = total.add(bet.getAmount());
        }
        if (total.compareTo(properties.getMaxBet()) > 0) {
            throw new IllegalArgumentException("本局总下注超过桌台最大限红");
        }
    }
}
