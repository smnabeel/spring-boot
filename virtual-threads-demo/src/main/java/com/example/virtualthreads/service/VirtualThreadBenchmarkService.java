package com.example.virtualthreads.service;

import com.example.virtualthreads.model.BenchmarkResult;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Benchmarks a traditional bounded platform thread pool against
 * {@link Executors#newVirtualThreadPerTaskExecutor()} for blocking I/O tasks.
 */
@Service
public class VirtualThreadBenchmarkService {

    private static final int DEFAULT_PLATFORM_POOL_SIZE = 16;

    public BenchmarkResult runComparison(int taskCount, long delayMs) {
        int safeTasks = Math.clamp(taskCount, 1, 2_000);
        long safeDelayMs = Math.clamp(delayMs, 1L, 1_000L);

        RunOutcome platformOutcome = runWithExecutor(
                Executors.newFixedThreadPool(DEFAULT_PLATFORM_POOL_SIZE),
                safeTasks,
                safeDelayMs
        );

        RunOutcome virtualOutcome = runWithExecutor(
                Executors.newVirtualThreadPerTaskExecutor(),
                safeTasks,
                safeDelayMs
        );

        double speedup = virtualOutcome.elapsedMs() == 0
                ? platformOutcome.elapsedMs()
                : Math.round(((double) platformOutcome.elapsedMs() / virtualOutcome.elapsedMs()) * 100.0) / 100.0;

        String summary = String.format(
                "Ran %d blocking tasks (%dms each): %d-thread platform pool took %dms vs Virtual Threads %dms (%.2fx faster)",
                safeTasks, safeDelayMs, DEFAULT_PLATFORM_POOL_SIZE,
                platformOutcome.elapsedMs(), virtualOutcome.elapsedMs(), speedup
        );

        return new BenchmarkResult(
                safeTasks,
                safeDelayMs,
                DEFAULT_PLATFORM_POOL_SIZE,
                platformOutcome.elapsedMs(),
                virtualOutcome.elapsedMs(),
                speedup,
                virtualOutcome.allVirtual(),
                summary
        );
    }

    private RunOutcome runWithExecutor(ExecutorService executor, int taskCount, long delayMs) {
        long startNanos = System.nanoTime();
        boolean allVirtual = true;

        try (executor) {
            List<Callable<Boolean>> tasks = new ArrayList<>(taskCount);
            for (int i = 0; i < taskCount; i++) {
                tasks.add(() -> {
                    // Simulates blocking I/O (HTTP call, JDBC query, file read).
                    // Virtual threads unmount from their carrier thread while sleeping/blocking.
                    Thread.sleep(Duration.ofMillis(delayMs));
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
            throw new IllegalStateException("Benchmark interrupted", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Benchmark task failed", e.getCause());
        }

        long elapsedMs = Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
        return new RunOutcome(elapsedMs, allVirtual);
    }

    private record RunOutcome(long elapsedMs, boolean allVirtual) {
    }
}
