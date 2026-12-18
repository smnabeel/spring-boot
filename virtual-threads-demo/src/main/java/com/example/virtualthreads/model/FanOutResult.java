package com.example.virtualthreads.model;

import java.util.List;

/**
 * Result of Spring @Async fan-out running on Virtual Threads with Semaphore-based concurrency limiting.
 */
public record FanOutResult(
        int totalItems,
        int maxConcurrencyLimit,
        int maxObservedConcurrency,
        long totalElapsedMs,
        boolean allTasksRanOnVirtualThreads,
        List<ItemOutcome> sampleOutcomes
) {
    public record ItemOutcome(
            int itemId,
            String threadName,
            boolean virtual,
            long elapsedMs
    ) {
    }
}
