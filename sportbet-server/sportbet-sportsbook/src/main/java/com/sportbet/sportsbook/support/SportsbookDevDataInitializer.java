package com.sportbet.sportsbook.support;

import com.sportbet.sportsbook.domain.entity.MatchInfo;
import com.sportbet.sportsbook.domain.entity.OddsInfo;
import com.sportbet.sportsbook.domain.enums.MatchBetStatus;
import com.sportbet.sportsbook.domain.enums.MatchStatus;
import com.sportbet.sportsbook.domain.enums.OddsStatus;
import com.sportbet.sportsbook.mapper.MatchInfoMapper;
import com.sportbet.sportsbook.mapper.OddsInfoMapper;
import com.sportbet.sportsbook.properties.SportsbookProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class SportsbookDevDataInitializer implements ApplicationRunner {

    private final MatchInfoMapper matchInfoMapper;
    private final OddsInfoMapper oddsInfoMapper;
    private final SportsbookProperties sportsbookProperties;

    @Override
    public void run(ApplicationArguments args) {
        if (!sportsbookProperties.isDevDataSeedEnabled()) {
            return;
        }
        seedDevMatches();
    }

    private void seedDevMatches() {
        LocalDateTime startTime = LocalDateTime.now().plusHours(2);
        int matchCount = 0;
        int oddsCount = 0;

        for (SportsbookMockData.MockMatch mock : SportsbookMockData.allMatches()) {
            upsertMatch(mock, startTime);
            matchCount++;
            for (SportsbookMockData.MockOdds mockOdds : mock.odds()) {
                upsertOdds(mockOdds);
                oddsCount++;
            }
        }

        log.info("Sportsbook dev data seeded: matches={}, odds={}", matchCount, oddsCount);
    }

    private void upsertMatch(SportsbookMockData.MockMatch mock, LocalDateTime startTime) {
        MatchInfo existing = matchInfoMapper.selectById(mock.matchId());
        if (existing == null) {
            MatchInfo match = new MatchInfo();
            match.setId(mock.matchId());
            match.setExternalId(mock.externalId());
            match.setSportType(mock.sportType());
            match.setLeagueName(mock.leagueName());
            match.setHomeTeam(mock.homeTeam());
            match.setAwayTeam(mock.awayTeam());
            match.setHomeScore(0);
            match.setAwayScore(0);
            match.setMatchStatus(MatchStatus.NOT_STARTED.getCode());
            match.setBetStatus(MatchBetStatus.OPEN.getCode());
            match.setStartTime(startTime);
            match.setCreatedAt(LocalDateTime.now());
            match.setUpdatedAt(LocalDateTime.now());
            matchInfoMapper.insert(match);
            return;
        }

        existing.setSportType(mock.sportType());
        existing.setLeagueName(mock.leagueName());
        existing.setHomeTeam(mock.homeTeam());
        existing.setAwayTeam(mock.awayTeam());
        existing.setHomeScore(0);
        existing.setAwayScore(0);
        existing.setMatchStatus(MatchStatus.NOT_STARTED.getCode());
        existing.setBetStatus(MatchBetStatus.OPEN.getCode());
        existing.setStartTime(startTime);
        existing.setEndTime(null);
        existing.setResultSource(null);
        existing.setUpdatedAt(LocalDateTime.now());
        matchInfoMapper.updateById(existing);
    }

    private void upsertOdds(SportsbookMockData.MockOdds mock) {
        OddsInfo existing = oddsInfoMapper.selectById(mock.oddsId());
        if (existing == null) {
            OddsInfo odds = new OddsInfo();
            odds.setId(mock.oddsId());
            odds.setMatchId(mock.matchId());
            odds.setExternalId("ODDS-" + mock.oddsId());
            odds.setMarketType(mock.marketType());
            odds.setBetType(SportsbookMockData.BET_TYPE);
            odds.setSelection(mock.selection());
            odds.setHandicap(mock.handicap());
            odds.setOdds(mock.odds());
            odds.setStatus(OddsStatus.OPEN.getCode());
            odds.setVersion(mock.version());
            odds.setCreatedAt(LocalDateTime.now());
            odds.setUpdatedAt(LocalDateTime.now());
            oddsInfoMapper.insert(odds);
            return;
        }

        existing.setMatchId(mock.matchId());
        existing.setExternalId("ODDS-" + mock.oddsId());
        existing.setMarketType(mock.marketType());
        existing.setBetType(SportsbookMockData.BET_TYPE);
        existing.setSelection(mock.selection());
        existing.setHandicap(mock.handicap());
        existing.setOdds(mock.odds());
        existing.setStatus(OddsStatus.OPEN.getCode());
        existing.setVersion(mock.version());
        existing.setUpdatedAt(LocalDateTime.now());
        oddsInfoMapper.updateById(existing);
    }
}
