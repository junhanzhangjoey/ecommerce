package com.junhan.ecommerce_backend.util;

import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.id.IdentifierGenerator;

public class SnowflakeIdGenerator implements IdentifierGenerator {

    private static final long MACHINE_ID      = 1L;
    private static final long EPOCH           = 1700000000000L; // 2023-11-15 起始纪元
    private static final long SEQUENCE_BITS   = 12L;
    private static final long MACHINE_BITS    = 10L;
    private static final long MAX_SEQUENCE    = ~(-1L << SEQUENCE_BITS); // 4095
    private static final long MACHINE_SHIFT   = SEQUENCE_BITS;
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + MACHINE_BITS;

    private long lastTimestamp = -1L;
    private long sequence      = 0L;

    @Override
    public synchronized Object generate(SharedSessionContractImplementor session, Object object) {
        long timestamp = System.currentTimeMillis();

        if (timestamp < lastTimestamp) {
            throw new RuntimeException("Clock moved backwards, refusing to generate ID");
        }

        if (timestamp == lastTimestamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            if (sequence == 0) {
                while (timestamp <= lastTimestamp) {//防止4095个sequence number 都被用完
                    timestamp = System.currentTimeMillis();
                }
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = timestamp;

        return ((timestamp - EPOCH) << TIMESTAMP_SHIFT)
                | (MACHINE_ID << MACHINE_SHIFT)
                | sequence;
    }
}
