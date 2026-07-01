package com.sportbet.sportsbook.websocket;



import com.sportbet.sportsbook.support.SportsbookMockData;

import com.sportbet.sportsbook.websocket.model.MatchDTO;

import com.sportbet.sportsbook.websocket.model.MatchUpdatePayload;

import com.sportbet.sportsbook.websocket.model.OddsDTO;

import com.sportbet.sportsbook.websocket.model.OddsUpdatePayload;

import jakarta.annotation.PostConstruct;

import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.scheduling.annotation.Scheduled;

import org.springframework.stereotype.Service;



import java.math.BigDecimal;

import java.math.RoundingMode;

import java.util.ArrayList;

import java.util.List;

import java.util.Map;

import java.util.concurrent.ConcurrentHashMap;

import java.util.concurrent.ThreadLocalRandom;



@Slf4j

@Service

@RequiredArgsConstructor

public class OddsSimulatorService {



    private static final BigDecimal MIN_ODDS = new BigDecimal("1.01");

    private static final BigDecimal MAX_ODDS = new BigDecimal("10.00");

    private static final String[] STATUSES = {"OPEN", "OPEN", "OPEN", "OPEN", "SUSPENDED", "CLOSED"};



    private final OddsPushService oddsPushService;



    @Value("${sportbet.websocket.simulator-delay-ms:2000}")

    private long simulatorDelayMs;



    @Value("${sportbet.websocket.simulator-odds-probability:85}")

    private int simulatorOddsProbability;



    private final Map<Long, MatchDTO> matchMap = new ConcurrentHashMap<>();

    private final Map<Long, OddsDTO> oddsMap = new ConcurrentHashMap<>();

    private final List<Long> matchIds = new ArrayList<>();

    private final List<Long> oddsIds = new ArrayList<>();



    @PostConstruct

    public void initMockData() {

        for (SportsbookMockData.MockMatch mockMatch : SportsbookMockData.allMatches()) {

            MatchDTO match = MatchDTO.builder()

                    .matchId(mockMatch.matchId())

                    .homeTeam(mockMatch.homeTeam())

                    .awayTeam(mockMatch.awayTeam())

                    .leagueName(mockMatch.leagueName())

                    .matchStatus("NOT_STARTED")

                    .homeScore(0)

                    .awayScore(0)

                    .build();

            matchMap.put(mockMatch.matchId(), match);

            matchIds.add(mockMatch.matchId());



            for (SportsbookMockData.MockOdds mockOdds : mockMatch.odds()) {

                OddsDTO odds = OddsDTO.builder()

                        .oddsId(mockOdds.oddsId())

                        .matchId(mockOdds.matchId())

                        .market(mockOdds.marketType())

                        .selection(mockOdds.selection())

                        .odds(mockOdds.odds())

                        .status("OPEN")

                        .version(System.currentTimeMillis())

                        .build();

                oddsMap.put(mockOdds.oddsId(), odds);

                oddsIds.add(mockOdds.oddsId());

            }

        }



        log.info("Odds simulator initialized: matches={}, odds={}", matchIds.size(), oddsIds.size());

    }



    @Scheduled(fixedDelayString = "${sportbet.websocket.simulator-delay-ms:2000}")

    public void simulateTick() {

        if (oddsPushService.activeConnections() == 0) {

            return;

        }



        ThreadLocalRandom random = ThreadLocalRandom.current();

        if (random.nextInt(100) < simulatorOddsProbability) {

            simulateOddsChange(random);

        }

        if (simulatorDelayMs >= 500 && random.nextInt(100) < 20) {

            simulateMatchChange(random);

        }

    }



    private void simulateOddsChange(ThreadLocalRandom random) {

        Long oddsId = oddsIds.get(random.nextInt(oddsIds.size()));

        OddsDTO current = oddsMap.get(oddsId);

        if (current == null) {

            return;

        }



        BigDecimal prevOdds = current.getOdds();

        BigDecimal delta = BigDecimal.valueOf(0.01 + random.nextDouble(0.19))

                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal nextOdds = random.nextBoolean()

                ? prevOdds.add(delta)

                : prevOdds.subtract(delta);

        nextOdds = clampOdds(nextOdds);



        String status = current.getStatus();

        if (random.nextInt(100) < 8) {

            status = STATUSES[random.nextInt(STATUSES.length)];

        } else if (!"OPEN".equals(status) && random.nextInt(100) < 40) {

            status = "OPEN";

        }



        long version = System.currentTimeMillis();

        OddsDTO updated = OddsDTO.builder()

                .oddsId(current.getOddsId())

                .matchId(current.getMatchId())

                .market(current.getMarket())

                .selection(current.getSelection())

                .odds(nextOdds)

                .status(status)

                .version(version)

                .build();

        oddsMap.put(oddsId, updated);



        oddsPushService.pushOddsUpdate(OddsUpdatePayload.builder()

                .matchId(updated.getMatchId())

                .oddsId(updated.getOddsId())

                .market(updated.getMarket())

                .selection(updated.getSelection())

                .odds(updated.getOdds())

                .prevOdds(prevOdds)

                .status(updated.getStatus())

                .version(updated.getVersion())

                .build());

    }



    private void simulateMatchChange(ThreadLocalRandom random) {

        Long matchId = matchIds.get(random.nextInt(matchIds.size()));

        MatchDTO current = matchMap.get(matchId);

        if (current == null) {

            return;

        }



        String status = current.getMatchStatus();

        int homeScore = current.getHomeScore();

        int awayScore = current.getAwayScore();



        switch (status) {

            case "NOT_STARTED" -> {

                if (random.nextInt(100) < 35) {

                    status = "LIVE";

                    homeScore = random.nextInt(3);

                    awayScore = random.nextInt(3);

                }

            }

            case "LIVE" -> {

                if (random.nextInt(100) < 25) {

                    if (random.nextBoolean()) {

                        homeScore++;

                    } else {

                        awayScore++;

                    }

                }

                if (random.nextInt(100) < 15) {

                    status = "FINISHED";

                }

            }

            case "FINISHED" -> {

                if (random.nextInt(100) < 20) {

                    status = "NOT_STARTED";

                    homeScore = 0;

                    awayScore = 0;

                }

            }

            default -> status = "NOT_STARTED";

        }



        MatchDTO updated = MatchDTO.builder()

                .matchId(matchId)

                .homeTeam(current.getHomeTeam())

                .awayTeam(current.getAwayTeam())

                .leagueName(current.getLeagueName())

                .matchStatus(status)

                .homeScore(homeScore)

                .awayScore(awayScore)

                .build();

        matchMap.put(matchId, updated);



        oddsPushService.pushMatchUpdate(MatchUpdatePayload.builder()

                .matchId(updated.getMatchId())

                .matchStatus(updated.getMatchStatus())

                .homeScore(updated.getHomeScore())

                .awayScore(updated.getAwayScore())

                .build());

    }



    public List<OddsDTO> snapshotOdds() {

        return new ArrayList<>(oddsMap.values());

    }



    public List<MatchDTO> snapshotMatches() {

        return new ArrayList<>(matchMap.values());

    }



    private BigDecimal clampOdds(BigDecimal odds) {

        if (odds.compareTo(MIN_ODDS) < 0) {

            return MIN_ODDS;

        }

        if (odds.compareTo(MAX_ODDS) > 0) {

            return MAX_ODDS;

        }

        return odds.setScale(2, RoundingMode.HALF_UP);

    }

}


