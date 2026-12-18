package com.example.virtualthreads.model;

/**
 * Result of demonstrating JEP 491 (Synchronize Virtual Threads without Pinning) in Java 25.
 */
public record SynchronizedDemoResult(
        int taskCount,
        long delayPerTaskMs,
        int availableProcessors,
        long totalElapsedMs,
        int maxConcurrentInsideSynchronized,
        boolean allVirtualTasksVerified,
        String explanation
) {
}
