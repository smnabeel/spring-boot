package com.example.virtualthreads.service;

import com.example.virtualthreads.model.FanOutResult;
import com.example.virtualthreads.model.FanOutResult.ItemOutcome;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Demonstrates two Spring Boot + Virtual Thread best practices:
 * <ol>
 *     <li>Using {@code @Async} backed automatically by Virtual Threads
 *         ({@code spring.threads.virtual.enabled=true})</li>
 *     <li>Bounding concurrency to a finite downstream resource with a {@link Semaphore}
 *         instead of pooling virtual threads</li>
 * </ol>
 */
@Service
public class AsyncFanOutService {

    private final AsyncWorker asyncWorker;

    public AsyncFanOutService(AsyncWorker asyncWorker) {
        this.asyncWorker = asyncWorker;
    }

    public FanOutResult executeFanOut(int itemCount, int maxConcurrency, long delayMs) {
        int safeItems = Math.clamp(itemCount, 1, 200);
        int safeLimit = Math.clamp(maxConcurrency, 1, 50);
        long safeDelayMs = Math.clamp(delayMs, 5L, 500L);

        Semaphore downstreamGuard = new Semaphore(safeLimit);
        AtomicInteger inFlight = new AtomicInteger(0);
        AtomicInteger maxObserved = new AtomicInteger(0);

        long startNanos = System.nanoTime();

        List<CompletableFuture<ItemOutcome>> futures = new ArrayList<>(safeItems);
        for (int i = 1; i <= safeItems; i++) {
            futures.add(asyncWorker.processItemAsync(i, safeDelayMs, downstreamGuard, inFlight, maxObserved));
        }

        List<ItemOutcome> outcomes = futures.stream()
                .map(CompletableFuture::join)
                .toList();

        long totalElapsedMs = Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
        boolean allVirtual = outcomes.stream().allMatch(ItemOutcome::virtual);

        List<ItemOutcome> sample = outcomes.subList(0, Math.min(outcomes.size(), 10));

        return new FanOutResult(
                safeItems,
                safeLimit,
                maxObserved.get(),
                totalElapsedMs,
                allVirtual,
                sample
        );
    }

    /**
     * Separate Spring bean so {@code @Async} proxy interception applies cleanly.
     */
    @Service
    public static class AsyncWorker {

        @Async
        public CompletableFuture<ItemOutcome> processItemAsync(
                int itemId,
                long delayMs,
                Semaphore downstreamGuard,
                AtomicInteger inFlight,
                AtomicInteger maxObserved
        ) {
            long itemStart = System.nanoTime();
            try {
                // Virtual threads park cheaply while waiting for a permit—no OS thread is wasted.
                downstreamGuard.acquire();
                try {
                    int current = inFlight.incrementAndGet();
                    maxObserved.accumulateAndGet(current, Math::max);
                    Thread.sleep(Duration.ofMillis(delayMs));
                } finally {
                    inFlight.decrementAndGet();
                    downstreamGuard.release();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Async virtual thread interrupted", e);
            }

            long elapsedMs = Duration.ofNanos(System.nanoTime() - itemStart).toMillis();
            Thread thread = Thread.currentThread();
            return CompletableFuture.completedFuture(
                    new ItemOutcome(itemId, thread.getName(), thread.isVirtual(), elapsedMs)
            );
        }
    }
}
