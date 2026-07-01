package com.sportbet.sportsbook.parlay.support;

import com.sportbet.sportsbook.domain.entity.BetDetail;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayItem;

public final class ParlayItemSettlementAdapter {

    private ParlayItemSettlementAdapter() {
    }

    public static BetDetail toBetDetail(ParlayItem item) {
        BetDetail detail = new BetDetail();
        detail.setMatchId(item.getMatchId());
        detail.setOddsId(item.getOddsId());
        detail.setMarketType(item.getMarketType());
        detail.setSelection(item.getSelection());
        detail.setHandicap(item.getHandicap());
        detail.setOddsValue(item.getOddsValue());
        detail.setOddsVersion(item.getOddsVersion());
        detail.setResult(item.getResult());
        return detail;
    }
}
