package com.sportbet.sportsbook.parlay.engine;

import com.sportbet.common.exception.BizException;
import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.entity.OddsInfo;
import com.sportbet.sportsbook.parlay.support.ParlayValidatedLeg;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParlayValidatorTest {

    @Test
    void validateSameMatchRule_rejectsDuplicateMatchWhenDisabled() {
        ParlayValidatedLeg leg1 = leg(1L, 100L);
        ParlayValidatedLeg leg2 = leg(2L, 100L);
        assertThrows(BizException.class,
                () -> ParlayValidator.validateSameMatchRule(List.of(leg1, leg2), false));
    }

    @Test
    void validateSameMatchRule_allowsDuplicateMatchWhenEnabled() {
        ParlayValidatedLeg leg1 = leg(1L, 100L);
        ParlayValidatedLeg leg2 = leg(2L, 100L);
        assertDoesNotThrow(() -> ParlayValidator.validateSameMatchRule(List.of(leg1, leg2), true));
    }

    @Test
    void validateLegCount_requiresAtLeastTwoLegs() {
        assertThrows(BizException.class,
                () -> ParlayValidator.validateLegCount(1, 2, 8));
    }

    private ParlayValidatedLeg leg(Long oddsId, Long matchId) {
        OddsInfo odds = new OddsInfo();
        odds.setId(oddsId);
        odds.setMatchId(matchId);
        odds.setOdds(new BigDecimal("2.00"));
        MatchInfo match = new MatchInfo();
        match.setId(matchId);
        return new ParlayValidatedLeg(odds, match);
    }
}
