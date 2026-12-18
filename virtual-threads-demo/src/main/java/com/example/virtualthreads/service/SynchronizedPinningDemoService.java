package com.example.virtualthreads.service;

import com.example.virtualthreads.model.SynchronizedDemoResult;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Demonstrates JEP 491 (Synchronize Virtual Threads without Pinning), standard in Java 25.
 *
 * <p>In Java 21-23, blocking inside a {@code synchronized} block pinned the virtual thread
 * to its carrier platform thread, limiting concurrency to {@code availableProcessors}.
 * In Java 25, virtual threads unmount cleanly even while holding intrinsic monitor locks,
 * allowing far more concurrent blocking operations inside {@code synchronized} blocks than CPU cores.
 */
@Service
public class SynchronizedPinningDemoService {

    public SynchronizedDemoResult demonstratePinningFreeSynchronized(int taskCount, long delayMs) {
        int safeTasks = Math.clamp(taskCount, 1, 500);
        long safeDelayMs = Math.clamp(delayMs, 10L, 1_000L);
        int processors = Runtime.getRuntime().availableProcessors();

        AtomicInteger activeInsideSync = new AtomicInteger(0);
        AtomicInteger maxConcurrentInsideSync = new AtomicInteger(0);
        boolean allVirtual = true;

        long startNanos = System.nanoTime();

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Callable<Boolean>> tasks = new ArrayList<>(safeTasks);
            for (int i = 0; i < safeTasks; i++) {
                // Distinct monitor per resource (e.g., per-connection or per-entity synchronized lock)
                final Object resourceMonitor = new Object();
                tasks.add(() -> {
                    synchronized (resourceMonitor) {
                        int active = activeInsideSync.incrementAndGet();
                        maxConcurrentInsideSync.accumulateAndGet(active, Math::max);
                        try {
                            // Blocking inside synchronized: Java 25 unmounts the virtual thread
                            // instead of pinning the carrier thread (JEP 491).
                            Thread.sleep(Duration.ofMillis(safeDelayMs));
                        } finally {
                            activeInsideSync.decrementAndGet();
                        }
                    }
                    return Thread.currentThread().isVirtual();
                });
            }

            List<Future<Boolean>> futures = executor.invokeAll(tasks);
            for (Future<Boolean> future : futures) {
                if (!future.get()) {
                    allVirtual = false;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Synchronized demo interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Synchronized demo task failed", e.getCause());
        }

        long elapsedMs = Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
        String explanation = String.format(
                "%d virtual threads blocked inside synchronized blocks for %dms each on %d CPU cores. "
                        + "Peak concurrency inside synchronized reached %d and completed in %dms (no carrier pinning, JEP 491).",
                safeTasks, safeDelayMs, processors, maxConcurrentInsideSync.get(), elapsedMs
        );

        return new SynchronizedDemoResult(
                safeTasks,
                safeDelayMs,
                processors,
                elapsedMs,
                maxConcurrentInsideSync.get(),
                allVirtual,
                explanation
        );
    }
}
