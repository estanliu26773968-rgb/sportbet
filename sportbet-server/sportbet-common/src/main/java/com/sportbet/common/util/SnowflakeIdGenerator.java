package com.sportbet.common.util;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Lightweight ID generator for bootstrap phase.
 * Replace with distributed snowflake in production cluster.
 */
@Component
public class SnowflakeIdGenerator {

    private final AtomicLong sequence = new AtomicLong(System.currentTimeMillis());

    public long nextId() {
        return sequence.incrementAndGet();
    }

    public String nextIdStr() {
        return String.valueOf(nextId());
    }
}
