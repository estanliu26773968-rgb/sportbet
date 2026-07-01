package com.sportbet.sportsbook.parlay.support;

import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.entity.OddsInfo;

public record ParlayValidatedLeg(OddsInfo odds, MatchInfo match) {
}
