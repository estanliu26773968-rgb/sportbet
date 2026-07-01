package com.sportbet.casino.service;

import com.sportbet.casino.domain.enums.TableRoundStatus;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class CasinoRoundStateService {

    private static final String ROUND_STATUS_PREFIX = "casino:round:status:";

    private final StringRedisTemplate stringRedisTemplate;

    public CasinoRoundStateService(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public String getRoundStatus(Long tableId, String roundNo) {
        String status = stringRedisTemplate.opsForValue().get(key(tableId, roundNo));
        if (status == null) {
            return TableRoundStatus.BETTING.getCode();
        }
        return status;
    }

    public void initRound(Long tableId, String roundNo) {
        setRoundStatus(tableId, roundNo, TableRoundStatus.BETTING);
    }

    public void setRoundStatus(Long tableId, String roundNo, TableRoundStatus status) {
        stringRedisTemplate.opsForValue().set(key(tableId, roundNo), status.getCode(), 24, TimeUnit.HOURS);
    }

    private String key(Long tableId, String roundNo) {
        return ROUND_STATUS_PREFIX + tableId + ":" + roundNo;
    }
}
