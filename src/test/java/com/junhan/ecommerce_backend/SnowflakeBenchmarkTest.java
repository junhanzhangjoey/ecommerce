package com.junhan.ecommerce_backend;

import com.junhan.ecommerce_backend.util.SnowflakeIdGenerator;
import org.junit.jupiter.api.Test;

public class SnowflakeBenchmarkTest {

    @Test
    public void testThroughput() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator();
        int count = 1_000_000;

        long start = System.currentTimeMillis();
        for (int i = 0; i < count; i++) {
            generator.generate(null, null);
        }
        long end = System.currentTimeMillis();

        long ms = end - start;
        long ops = count * 1000L / ms;
        System.out.println("=== Snowflake Benchmark ===");
        System.out.println("Generated " + count + " IDs in " + ms + "ms");
        System.out.println("Throughput: " + ops + " OPS");
    }
}
