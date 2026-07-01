package com.sportbet.risk.exposure.support;

/**
 * Redis Lua scripts for atomic exposure reservation.
 * Keys: market:exposure:{tenantId}:{oddsId}, user:exposure:{tenantId}:{userId}:{currency}
 */
public final class ExposureRedisScript {

    private ExposureRedisScript() {
    }

    public static final String RESERVE_SCRIPT = """
            local current = tonumber(redis.call('HGET', KEYS[1], 'current') or '0')
            local reserved = tonumber(redis.call('HGET', KEYS[1], 'reserved') or '0')
            local delta = tonumber(ARGV[1])
            local maxExp = tonumber(ARGV[2])
            if current + reserved + delta > maxExp then
              return 0
            end
            redis.call('HINCRBYFLOAT', KEYS[1], 'reserved', delta)
            return 1
            """;

    public static final String RELEASE_RESERVED_SCRIPT = """
            local delta = tonumber(ARGV[1])
            local reserved = tonumber(redis.call('HGET', KEYS[1], 'reserved') or '0')
            if reserved < delta then
              redis.call('HSET', KEYS[1], 'reserved', '0')
            else
              redis.call('HINCRBYFLOAT', KEYS[1], 'reserved', -delta)
            end
            return 1
            """;

    public static final String COMMIT_SCRIPT = """
            local delta = tonumber(ARGV[1])
            redis.call('HINCRBYFLOAT', KEYS[1], 'reserved', -delta)
            redis.call('HINCRBYFLOAT', KEYS[1], 'current', delta)
            return 1
            """;

    public static final String RELEASE_CURRENT_SCRIPT = """
            local delta = tonumber(ARGV[1])
            local current = tonumber(redis.call('HGET', KEYS[1], 'current') or '0')
            if current < delta then
              redis.call('HSET', KEYS[1], 'current', '0')
            else
              redis.call('HINCRBYFLOAT', KEYS[1], 'current', -delta)
            end
            return 1
            """;

    public static String marketKey(long tenantId, long oddsId) {
        return "market:exposure:" + tenantId + ":" + oddsId;
    }

    public static String userKey(long tenantId, long userId, String currency) {
        return "user:exposure:" + tenantId + ":" + userId + ":" + currency;
    }

    public static String parlayKey(String orderNo) {
        return "parlay:exposure:" + orderNo;
    }

    public static String idempotentKey(long userId, String idempotentKey) {
        return "exposure:idempotent:" + userId + ":" + idempotentKey;
    }

    public static String reservationKey(String reservationNo) {
        return "exposure:reserve:" + reservationNo;
    }
}
