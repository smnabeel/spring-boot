package com.example.virtualthreads.model;

/**
 * Side-by-side latency comparison between a bounded platform thread pool
 * and Java 25 Virtual Threads for blocking I/O workloads.
 */
public record BenchmarkResult(
        int taskCount,
        long simulatedIoDelayMs,
        int platformPoolSize,
        long platformDurationMs,
        long virtualDurationMs,
        double speedupFactor,
        boolean allVirtualTasksVerified,
        String summary
) {
}
