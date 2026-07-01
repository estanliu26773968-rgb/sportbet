package com.sportbet.sportsbook.parlay.support;

import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayItem;
import com.sportbet.sportsbook.util.SettlementUtil;

public final class ParlayLegResultEvaluator {

    private ParlayLegResultEvaluator() {
    }

    public static String evaluateLeg(MatchInfo match, ParlayItem item) {
        return SettlementUtil.evaluateDetail(match, ParlayItemSettlementAdapter.toBetDetail(item));
    }
}
