package com.sportbet.casino.baccarat.service.impl;

import com.sportbet.casino.baccarat.entity.BaccaratRound;
import com.sportbet.casino.baccarat.entity.BaccaratTable;
import com.sportbet.casino.baccarat.mapper.BaccaratRoundMapper;
import com.sportbet.casino.baccarat.mapper.BaccaratTableMapper;
import com.sportbet.casino.baccarat.properties.BaccaratProperties;
import com.sportbet.common.tenant.TenantContext;
import com.sportbet.casino.baccarat.service.BaccaratRoundService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class BaccaratRoundScheduler {

    private final BaccaratProperties properties;
    private final BaccaratTableMapper tableMapper;
    private final BaccaratRoundMapper roundMapper;
    private final BaccaratRoundService roundService;

    public BaccaratRoundScheduler(BaccaratProperties properties,
                                  BaccaratTableMapper tableMapper,
                                  BaccaratRoundMapper roundMapper,
                                  BaccaratRoundService roundService) {
        this.properties = properties;
        this.tableMapper = tableMapper;
        this.roundMapper = roundMapper;
        this.roundService = roundService;
    }

    @Scheduled(fixedDelay = 1000)
    public void tick() {
        if (!properties.isEnabled()) {
            return;
        }
        List<BaccaratTable> openTables = tableMapper.selectOpenTables(TenantContext.getTenantId());
        for (BaccaratTable table : openTables) {
            try {
                BaccaratRound round = roundMapper.selectActiveRound(table.getId());
                if (round == null) {
                    roundService.ensureActiveRound(table);
                } else {
                    roundService.advanceRoundLifecycle(round);
                }
            } catch (Exception ex) {
                log.error("baccarat round scheduler failed, tableId={}", table.getId(), ex);
            }
        }
    }
}
