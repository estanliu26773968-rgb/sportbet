package com.sportbet.sportsbook.parlay.service;

public interface ParlaySettlementService {

    void settleByMatch(Long matchId);

    void cancelParlayOrder(String orderNo, String reason);
}
