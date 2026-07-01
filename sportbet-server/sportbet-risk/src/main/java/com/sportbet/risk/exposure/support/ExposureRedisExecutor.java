package com.sportbet.risk.exposure.support;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class ExposureRedisExecutor {

    private static final DefaultRedisScript<Long> RESERVE_SCRIPT = new DefaultRedisScript<>(
            ExposureRedisScript.RESERVE_SCRIPT, Long.class);
    private static final DefaultRedisScript<Long> RELEASE_RESERVED_SCRIPT = new DefaultRedisScript<>(
            ExposureRedisScript.RELEASE_RESERVED_SCRIPT, Long.class);
    private static final DefaultRedisScript<Long> COMMIT_SCRIPT = new DefaultRedisScript<>(
            ExposureRedisScript.COMMIT_SCRIPT, Long.class);
    private static final DefaultRedisScript<Long> RELEASE_CURRENT_SCRIPT = new DefaultRedisScript<>(
            ExposureRedisScript.RELEASE_CURRENT_SCRIPT, Long.class);

    private final StringRedisTemplate redisTemplate;

    public ExposureRedisExecutor(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public record ReserveOp(String redisKey, BigDecimal delta, BigDecimal maxExposure) {
    }

    /**
     * Atomically reserve all ops; rollback partial on failure.
     */
    public boolean batchReserve(List<ReserveOp> ops) {
        List<ReserveOp> succeeded = new ArrayList<>();
        for (ReserveOp op : ops) {
            ensureHashInitialized(op.redisKey(), op.maxExposure());
            Long ok = redisTemplate.execute(RESERVE_SCRIPT,
                    Collections.singletonList(op.redisKey()),
                    op.delta().toPlainString(),
                    op.maxExposure().toPlainString());
            if (ok == null || ok != 1L) {
                batchReleaseReserved(succeeded);
                return false;
            }
            succeeded.add(op);
        }
        return true;
    }

    public void batchReleaseReserved(List<ReserveOp> ops) {
        for (ReserveOp op : ops) {
            try {
                redisTemplate.execute(RELEASE_RESERVED_SCRIPT,
                        Collections.singletonList(op.redisKey()),
                        op.delta().toPlainString());
            } catch (Exception ex) {
                log.warn("Redis release reserved failed, key={}", op.redisKey(), ex);
            }
        }
    }

    public void batchCommit(List<ReserveOp> ops) {
        for (ReserveOp op : ops) {
            redisTemplate.execute(COMMIT_SCRIPT,
                    Collections.singletonList(op.redisKey()),
                    op.delta().toPlainString());
        }
    }

    public void syncFromDb(String redisKey, BigDecimal max, BigDecimal current,
                           BigDecimal reserved, int version) {
        redisTemplate.opsForHash().putAll(redisKey, Map.of(
                "max", max.toPlainString(),
                "current", current.toPlainString(),
                "reserved", reserved.toPlainString(),
                "version", String.valueOf(version)
        ));
    }

    public BigDecimal availableFromRedis(String redisKey, BigDecimal max, BigDecimal current, BigDecimal reserved) {
        Map<Object, Object> hash = redisTemplate.opsForHash().entries(redisKey);
        if (hash.isEmpty()) {
            return max.subtract(current).subtract(reserved);
        }
        BigDecimal maxVal = toDecimal(hash.get("max"), max);
        BigDecimal cur = toDecimal(hash.get("current"), current);
        BigDecimal res = toDecimal(hash.get("reserved"), reserved);
        return maxVal.subtract(cur).subtract(res);
    }

    public void cacheParlayExposure(String orderNo, BigDecimal totalLiability, Long userId, String reservationNo) {
        String key = ExposureRedisScript.parlayKey(orderNo);
        redisTemplate.opsForHash().putAll(key, Map.of(
                "total", totalLiability.toPlainString(),
                "state", "RESERVED",
                "userId", String.valueOf(userId),
                "reservationNo", reservationNo
        ));
        redisTemplate.expire(key, Duration.ofMinutes(30));
    }

    public void updateParlayState(String orderNo, String state) {
        String key = ExposureRedisScript.parlayKey(orderNo);
        if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
            redisTemplate.opsForHash().put(key, "state", state);
        }
    }

    public void batchReleaseCurrent(List<ReserveOp> ops) {
        for (ReserveOp op : ops) {
            try {
                redisTemplate.execute(RELEASE_CURRENT_SCRIPT,
                        Collections.singletonList(op.redisKey()),
                        op.delta().toPlainString());
            } catch (Exception ex) {
                log.warn("Redis release current failed, key={}", op.redisKey(), ex);
            }
        }
    }

    public void cacheIdempotent(Long userId, String idempotentKey, String reservationNo) {
        String key = ExposureRedisScript.idempotentKey(userId, idempotentKey);
        redisTemplate.opsForValue().set(key, reservationNo, Duration.ofMinutes(30));
    }

    public String getCachedReservationNo(Long userId, String idempotentKey) {
        return redisTemplate.opsForValue().get(ExposureRedisScript.idempotentKey(userId, idempotentKey));
    }

    public record ExposureHashSnapshot(BigDecimal max, BigDecimal current, BigDecimal reserved, int version) {
    }

    public ExposureHashSnapshot readHash(String redisKey) {
        Map<Object, Object> hash = redisTemplate.opsForHash().entries(redisKey);
        if (hash.isEmpty()) {
            return null;
        }
        return new ExposureHashSnapshot(
                toDecimal(hash.get("max"), BigDecimal.ZERO),
                toDecimal(hash.get("current"), BigDecimal.ZERO),
                toDecimal(hash.get("reserved"), BigDecimal.ZERO),
                Integer.parseInt(hash.getOrDefault("version", "0").toString())
        );
    }

    private void ensureHashInitialized(String key, BigDecimal max) {
        if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
            return;
        }
        redisTemplate.opsForHash().putAll(key, Map.of(
                "max", max.toPlainString(),
                "current", "0",
                "reserved", "0",
                "version", "0"
        ));
    }

    private BigDecimal toDecimal(Object val, BigDecimal fallback) {
        if (val == null) {
            return fallback;
        }
        return new BigDecimal(val.toString());
    }
}
