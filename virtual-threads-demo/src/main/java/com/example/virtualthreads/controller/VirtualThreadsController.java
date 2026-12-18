package com.example.virtualthreads.controller;

import com.example.virtualthreads.model.BenchmarkResult;
import com.example.virtualthreads.model.FanOutResult;
import com.example.virtualthreads.model.ScopedContextResult;
import com.example.virtualthreads.model.SynchronizedDemoResult;
import com.example.virtualthreads.model.ThreadInfo;
import com.example.virtualthreads.service.AsyncFanOutService;
import com.example.virtualthreads.service.ScheduledHeartbeatService;
import com.example.virtualthreads.service.ScheduledHeartbeatService.HeartbeatSnapshot;
import com.example.virtualthreads.service.ScopedContextService;
import com.example.virtualthreads.service.SynchronizedPinningDemoService;
import com.example.virtualthreads.service.VirtualThreadBenchmarkService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * REST endpoints demonstrating Java 25 Virtual Threads in Spring Boot 4.
 *
 * <p>Because {@code spring.threads.virtual.enabled=true} is configured, every HTTP request
 * handled by this controller executes directly on a Tomcat Virtual Thread.
 */
@RestController
@RequestMapping("/api/v1/threads")
public class VirtualThreadsController {

    private final VirtualThreadBenchmarkService benchmarkService;
    private final ScopedContextService scopedContextService;
    private final SynchronizedPinningDemoService synchronizedPinningDemoService;
    private final AsyncFanOutService asyncFanOutService;
    private final ScheduledHeartbeatService scheduledHeartbeatService;

    public VirtualThreadsController(
            VirtualThreadBenchmarkService benchmarkService,
            ScopedContextService scopedContextService,
            SynchronizedPinningDemoService synchronizedPinningDemoService,
            AsyncFanOutService asyncFanOutService,
            ScheduledHeartbeatService scheduledHeartbeatService
    ) {
        this.benchmarkService = benchmarkService;
        this.scopedContextService = scopedContextService;
        this.synchronizedPinningDemoService = synchronizedPinningDemoService;
        this.asyncFanOutService = asyncFanOutService;
        this.scheduledHeartbeatService = scheduledHeartbeatService;
    }

    /**
     * Shows that the incoming Tomcat HTTP request itself is running on a Virtual Thread.
     */
    @GetMapping("/info")
    public ThreadInfo currentThreadInfo(@RequestParam(defaultValue = "0") long simulateIoMs) throws InterruptedException {
        long safeDelay = Math.clamp(simulateIoMs, 0L, 2_000L);
        if (safeDelay > 0) {
            Thread.sleep(Duration.ofMillis(safeDelay));
        }
        return ThreadInfo.current();
    }

    /**
     * Benchmarks a bounded platform thread pool against Virtual Threads on blocking I/O tasks.
     */
    @GetMapping("/benchmark")
    public BenchmarkResult benchmark(
            @RequestParam(defaultValue = "200") int tasks,
            @RequestParam(defaultValue = "50") long delayMs
    ) {
        return benchmarkService.runComparison(tasks, delayMs);
    }

    /**
     * Demonstrates Java 25 finalized ScopedValue (JEP 506) context propagation on Virtual Threads.
     */
    @GetMapping("/scoped-context")
    public ScopedContextResult scopedContext(
            @RequestParam(defaultValue = "alice") String userId,
            @RequestParam(defaultValue = "acme-corp") String tenant
    ) {
        return scopedContextService.demonstrateScopedValue(userId, tenant);
    }

    /**
     * Demonstrates JEP 491 pinning-free {@code synchronized} blocks on Java 25 Virtual Threads.
     */
    @GetMapping("/synchronized-demo")
    public SynchronizedDemoResult synchronizedDemo(
            @RequestParam(defaultValue = "60") int tasks,
            @RequestParam(defaultValue = "50") long delayMs
    ) {
        return synchronizedPinningDemoService.demonstratePinningFreeSynchronized(tasks, delayMs);
    }

    /**
     * Demonstrates Spring {@code @Async} running on Virtual Threads with Semaphore concurrency limiting.
     */
    @GetMapping("/fan-out")
    public FanOutResult fanOut(
            @RequestParam(defaultValue = "24") int items,
            @RequestParam(defaultValue = "6") int maxConcurrency,
            @RequestParam(defaultValue = "40") long delayMs
    ) {
        return asyncFanOutService.executeFanOut(items, maxConcurrency, delayMs);
    }

    /**
     * Returns the latest {@code @Scheduled} heartbeat showing scheduled tasks run on Virtual Threads.
     */
    @GetMapping("/scheduled-heartbeat")
    public HeartbeatSnapshot scheduledHeartbeat() {
        HeartbeatSnapshot snapshot = scheduledHeartbeatService.getLastHeartbeat();
        if (snapshot == null) {
            scheduledHeartbeatService.recordHeartbeat();
            snapshot = scheduledHeartbeatService.getLastHeartbeat();
        }
        return snapshot;
    }
}
