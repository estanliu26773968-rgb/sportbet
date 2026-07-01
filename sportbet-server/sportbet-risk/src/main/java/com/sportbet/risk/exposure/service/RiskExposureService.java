package com.sportbet.risk.exposure.service;

import com.sportbet.risk.exposure.domain.dto.ExposureCheckRequest;
import com.sportbet.risk.exposure.domain.vo.ExposureCheckResult;
import com.sportbet.risk.exposure.domain.vo.ExposureReserveResult;

/**
 * Market / user / parlay exposure control.
 * <p>
 * Integration point: call {@link #checkExposure} then {@link #reserveExposure} synchronously
 * inside {@code ParlayServiceImpl} / {@code SportsbookServiceImpl} before order INSERT.
 * Call {@link #commitExposure} / {@link #releaseExposure} from wallet MQ consumers.
 */
public interface RiskExposureService {

    /**
     * Read-only fast reject. Uses Redis hash; no mutation.
     */
    ExposureCheckResult checkExposure(ExposureCheckRequest request);

    /**
     * Atomic reserve (Redis Lua + DB transaction).
     * Idempotent on {@code idempotentKey}.
     */
    ExposureReserveResult reserveExposure(ExposureCheckRequest request);

    /**
     * RESERVED -&gt; COMMITTED after wallet freeze success.
     * Idempotent on {@code bizOrderNo}.
     */
    void commitExposure(String bizOrderNo);

    /**
     * Release reserved or committed exposure on cancel/freeze-fail/TTL.
     */
    void releaseExposure(String reservationNo, String reason);

    /**
     * Release by order number (consumer convenience).
     */
    void releaseExposureByOrderNo(String bizOrderNo, String reason);

    /**
     * Reduce exposure after settlement (WIN/LOSE/VOID). COMMITTED -&gt; SETTLED.
     */
    void releaseExposureOnSettle(String bizOrderNo, String settleResult);

    /**
     * Alias for settlement hook used by sportsbook / parlay settlement.
     */
    void releaseOnSettle(String bizOrderNo, String settleResult);
}
