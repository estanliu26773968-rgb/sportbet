package com.sportbet.sportsbook.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sportbet.common.enums.ResultCodeEnum;
import com.sportbet.common.exception.BizException;
import com.sportbet.sportsbook.domain.entity.BetOrder;
import com.sportbet.sportsbook.domain.enums.BetOrderStatus;
import com.sportbet.sportsbook.domain.vo.BetCreateVO;
import com.sportbet.sportsbook.mapper.BetOrderMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Service
public class SportsbookIdempotentService {

    private static final String BET_PREFIX = "sportsbook:bet:idempotent:";
    private static final String LOCK_PREFIX = "sportsbook:bet:lock:";
    private static final int LOCK_MAX_RETRIES = 2;

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final BetOrderMapper betOrderMapper;

    public SportsbookIdempotentService(StringRedisTemplate stringRedisTemplate,
                                       ObjectMapper objectMapper,
                                       BetOrderMapper betOrderMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.betOrderMapper = betOrderMapper;
    }

    /**
     * Redis cache first, then DB unique row — dual idempotent read path.
     */
    public BetCreateVO resolveExistingBet(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        BetCreateVO cached = getCachedBet(userId, idempotentKey);
        if (cached != null) {
            return cached;
        }
        BetOrder existing = betOrderMapper.selectByUserAndIdempotent(userId, idempotentKey);
        if (existing == null) {
            return null;
        }
        BetCreateVO vo = toBetCreateVO(existing);
        cacheBet(userId, idempotentKey, vo);
        return vo;
    }

    public <T> T withIdempotentLock(Long userId, String idempotentKey, Supplier<T> action) {
        return withIdempotentLock(userId, 0L, idempotentKey, action);
    }

    /**
     * user+match scoped lock reduces cross-match contention; retries with jitter on lock miss.
     */
    public <T> T withIdempotentLock(Long userId, Long matchId, String idempotentKey, Supplier<T> action) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return action.get();
        }
        BetCreateVO existing = resolveExistingBet(userId, idempotentKey);
        if (existing != null) {
            @SuppressWarnings("unchecked")
            T cast = (T) existing;
            return cast;
        }

        String lockKey = LOCK_PREFIX + userId + ":" + matchId + ":" + idempotentKey;
        boolean acquired = acquireLockWithRetry(lockKey);
        if (!acquired) {
            BetCreateVO again = resolveExistingBet(userId, idempotentKey);
            if (again != null) {
                @SuppressWarnings("unchecked")
                T cast = (T) again;
                return cast;
            }
            throw new BizException(ResultCodeEnum.BET_REJECTED, "投注请求被拒绝，请稍后重试");
        }
        try {
            BetCreateVO again = resolveExistingBet(userId, idempotentKey);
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

    private boolean acquireLockWithRetry(String lockKey) {
        for (int attempt = 0; attempt <= LOCK_MAX_RETRIES; attempt++) {
            Boolean ok = stringRedisTemplate.opsForValue()
                    .setIfAbsent(lockKey, "1", 30, TimeUnit.SECONDS);
            if (Boolean.TRUE.equals(ok)) {
                return true;
            }
            if (attempt < LOCK_MAX_RETRIES) {
                sleepJitter();
            }
        }
        return false;
    }

    private static void sleepJitter() {
        try {
            Thread.sleep(50L + ThreadLocalRandom.current().nextInt(51));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    public BetCreateVO getCachedBet(Long userId, String idempotentKey) {
        if (idempotentKey == null || idempotentKey.isBlank()) {
            return null;
        }
        String json = stringRedisTemplate.opsForValue().get(betKey(userId, idempotentKey));
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, BetCreateVO.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    public void cacheBet(Long userId, String idempotentKey, BetCreateVO result) {
        if (idempotentKey == null || idempotentKey.isBlank() || result == null) {
            return;
        }
        try {
            stringRedisTemplate.opsForValue().set(
                    betKey(userId, idempotentKey),
                    objectMapper.writeValueAsString(result),
                    24,
                    TimeUnit.HOURS);
        } catch (JsonProcessingException ignored) {
            // ignore cache failure
        }
    }

    public BetCreateVO toBetCreateVO(BetOrder order) {
        BetOrderStatus status = BetOrderStatus.fromCode(order.getStatus());
        return BetCreateVO.builder()
                .orderNo(order.getOrderNo())
                .betType(order.getBetType())
                .totalStake(order.getTotalStake())
                .totalOdds(order.getTotalOdds())
                .potentialWin(order.getPotentialWin())
                .status(order.getStatus())
                .statusDesc(status != null ? status.getDesc() : null)
                .build();
    }

    public BetCreateVO handleDuplicateInsert(Long userId, String idempotentKey, DuplicateKeyException ex) {
        BetOrder dup = betOrderMapper.selectByUserAndIdempotent(userId, idempotentKey);
        if (dup == null) {
            throw ex;
        }
        BetCreateVO vo = toBetCreateVO(dup);
        cacheBet(userId, idempotentKey, vo);
        return vo;
    }

    private String betKey(Long userId, String idempotentKey) {
        return BET_PREFIX + userId + ":" + idempotentKey;
    }
}
