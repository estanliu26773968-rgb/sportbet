package com.sportbet.api.snapshot;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class UserStateQueryDTO {

    private Integer betPageSize = 20;
    private Integer matchPageSize = 10;
    private Integer ledgerSize = 20;
    private String oddsMatchIds;

    public Integer getBetPageSize() {
        return betPageSize;
    }

    public void setBetPageSize(Integer betPageSize) {
        this.betPageSize = betPageSize;
    }

    public Integer getMatchPageSize() {
        return matchPageSize;
    }

    public void setMatchPageSize(Integer matchPageSize) {
        this.matchPageSize = matchPageSize;
    }

    public Integer getLedgerSize() {
        return ledgerSize;
    }

    public void setLedgerSize(Integer ledgerSize) {
        this.ledgerSize = ledgerSize;
    }

    public String getOddsMatchIds() {
        return oddsMatchIds;
    }

    public void setOddsMatchIds(String oddsMatchIds) {
        this.oddsMatchIds = oddsMatchIds;
    }

    public List<Long> parseOddsMatchIds() {
        if (oddsMatchIds == null || oddsMatchIds.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(oddsMatchIds.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .collect(Collectors.toList());
    }
}
