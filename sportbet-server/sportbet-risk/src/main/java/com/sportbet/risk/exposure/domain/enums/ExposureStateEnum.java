package com.sportbet.risk.exposure.domain.enums;

/**
 * Exposure reservation lifecycle.
 * AVAILABLE is implicit capacity; persisted states start at RESERVED.
 */
public enum ExposureStateEnum {
    RESERVED,
    COMMITTED,
    SETTLED,
    RELEASED
}
