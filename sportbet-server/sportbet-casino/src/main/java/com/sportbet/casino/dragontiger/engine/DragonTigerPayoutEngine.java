package com.sportbet.casino.dragontiger.engine;

import com.sportbet.casino.dragontiger.domain.enums.DtBetType;
import com.sportbet.casino.dragontiger.domain.enums.DtSettleStatus;
import com.sportbet.casino.dragontiger.domain.enums.DtWinner;
import com.sportbet.casino.dragontiger.engine.model.DealOutcome;
import com.sportbet.casino.dragontiger.engine.model.DtBetLine;
import com.sportbet.casino.dragontiger.engine.model.DtLineResult;
import com.sportbet.casino.dragontiger.engine.model.DtPayoutResult;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Component
public class DragonTigerPayoutEngine {

    public DtPayoutResult calculate(List<DtBetLine> bets, DealOutcome outcome) {
        List<DtLineResult> lineResults = new ArrayList<>();
        BigDecimal totalBet = BigDecimal.ZERO;
        BigDecimal totalPayout = BigDecimal.ZERO;

        for (DtBetLine bet : bets) {
            boolean hit = isHit(bet.getBetType(), outcome);
            BigDecimal multiplier = hit ? totalReturnMultiplier(bet.getBetType()) : BigDecimal.ZERO;
            BigDecimal payout = bet.getAmount().multiply(multiplier).setScale(4, RoundingMode.HALF_UP);
            totalBet = totalBet.add(bet.getAmount());
            totalPayout = totalPayout.add(payout);
            lineResults.add(DtLineResult.builder()
                    .betType(bet.getBetType())
                    .betAmount(bet.getAmount())
                    .hit(hit)
                    .multiplier(multiplier)
                    .payoutAmount(payout)
                    .build());
        }

        DtSettleStatus settleStatus = totalPayout.compareTo(BigDecimal.ZERO) > 0
                ? DtSettleStatus.WIN : DtSettleStatus.LOSE;

        return DtPayoutResult.builder()
                .dealOutcome(outcome)
                .totalBet(totalBet.setScale(4, RoundingMode.HALF_UP))
                .totalPayout(totalPayout.setScale(4, RoundingMode.HALF_UP))
                .settleStatus(settleStatus)
                .lineResults(lineResults)
                .build();
    }

    boolean isHit(DtBetType betType, DealOutcome outcome) {
        return switch (betType) {
            case DRAGON -> outcome.getWinner() == DtWinner.DRAGON;
            case TIGER -> outcome.getWinner() == DtWinner.TIGER;
            case TIE -> outcome.getWinner() == DtWinner.TIE;
            case DRAGON_ODD -> outcome.getDragonRank() % 2 == 1;
            case DRAGON_EVEN -> outcome.getDragonRank() % 2 == 0;
            case TIGER_ODD -> outcome.getTigerRank() % 2 == 1;
            case TIGER_EVEN -> outcome.getTigerRank() % 2 == 0;
            case RED -> outcome.isDragonRed();
            case BLACK -> !outcome.isDragonRed();
        };
    }

    BigDecimal totalReturnMultiplier(DtBetType betType) {
        return switch (betType) {
            case DRAGON, TIGER, DRAGON_ODD, DRAGON_EVEN, TIGER_ODD, TIGER_EVEN, RED, BLACK ->
                    new BigDecimal("2");
            case TIE -> new BigDecimal("9");
        };
    }
}
