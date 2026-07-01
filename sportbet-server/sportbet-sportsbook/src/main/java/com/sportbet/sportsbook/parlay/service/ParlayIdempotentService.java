package com.sportbet.sportsbook.parlay.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.sportsbook.parlay.domain.entity.ParlayOrder;
import com.sportbet.sportsbook.parlay.domain.enums.ParlayOrderStatus;
import com.sportbet.sportsbook.parlay.domain.vo.ParlayPlaceVO;
import com.sportbet.sportsbook.parlay.mapper.ParlayOrderMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Service
public class ParlayIdempotentService {

    private static final String PREFIX = "sportsbook:parlay:idempotent:";
    private static final String LOCK_PREFIX = "sportsbook:parlay:lock:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final ParlayOrderMapper parlayOrderMapper;

    public ParlayIdempotentService(StringRedisTemplate stringRedisTemplate,
                                   ObjectMapper objectMapper,
                                   ParlayOrderMapper parlayOrderMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.parlayOrderMapper = parlayOrderMapper;
    }

    public ParlayPlaceVO resolveExisting(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        ParlayPlaceVO cached = getCached(userId, idempotentKey);
        if (cached != null) {
            return cached;
        }
        ParlayOrder existing = parlayOrderMapper.selectByUserAndIdempotent(userId, idempotentKey);
        if (existing == null) {
            return null;
        }
        ParlayPlaceVO vo = toPlaceVO(existing);
        cache(userId, idempotentKey, vo);
        return vo;
    }

    public <T> T withLock(Long userId, String idempotentKey, Supplier<T> action) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return action.get();
        }
        String lockKey = LOCK_PREFIX + userId + ":" + idempotentKey;
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", 30, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(acquired)) {
            ParlayPlaceVO existing = resolveExisting(userId, idempotentKey);
            if (existing != null) {
                @SuppressWarnings("unchecked")
                T cast = (T) existing;
                return cast;
            }
            throw new BizException(ResultCodeEnum.DUPLICATE_OPERATION, "重复请求处理中，请稍后重试");
        }
        try {
            ParlayPlaceVO again = resolveExisting(userId, idempotentKey);
            if (again != null) {
                @SuppressWarnings("unchecked")
                T cast = (T) again;
                return cast;
            }
            return action.get();
        } finally {
            stringRedisTemplate.delete(lockKey);
        }
    }

    public ParlayPlaceVO getCached(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        String json = stringRedisTemplate.opsForValue().get(key(userId, idempotentKey));
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, ParlayPlaceVO.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    public void cache(Long userId, String idempotentKey, ParlayPlaceVO result) {
        if (idempotentKey == null || idempotentKey.isBlank() || result == null) {
            return;
        }
        try {
            stringRedisTemplate.opsForValue().set(
                    key(userId, idempotentKey),
                    objectMapper.writeValueAsString(result),
                    24,
                    TimeUnit.HOURS);
        } catch (JsonProcessingException ignored) {
            // ignore
        }
    }

    public ParlayPlaceVO toPlaceVO(ParlayOrder order) {
        ParlayOrderStatus status = ParlayOrderStatus.fromCode(order.getStatus());
        return ParlayPlaceVO.builder()
                .orderNo(order.getOrderNo())
                .betCount(order.getBetCount())
                .stakeAmount(order.getStakeAmount())
                .totalOdds(order.getTotalOdds())
                .potentialWin(order.getPotentialWin())
                .status(order.getStatus())
                .statusDesc(status != null ? status.getDesc() : null)
                .build();
    }

    public ParlayPlaceVO handleDuplicate(Long userId, String idempotentKey, DuplicateKeyException ex) {
        ParlayOrder dup = parlayOrderMapper.selectByUserAndIdempotent(userId, idempotentKey);
        if (dup == null) {
            throw ex;
        }
        ParlayPlaceVO vo = toPlaceVO(dup);
        cache(userId, idempotentKey, vo);
        return vo;
    }

    private String key(Long userId, String idempotentKey) {
        return PREFIX + userId + ":" + idempotentKey;
    }
}
