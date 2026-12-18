package com.example.virtualthreads.service;

import com.example.virtualthreads.model.ThreadInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Demonstrates that Spring {@code @Scheduled} tasks automatically run on Virtual Threads
 * when {@code spring.threads.virtual.enabled=true} is enabled.
 */
@Service
public class ScheduledHeartbeatService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledHeartbeatService.class);

    private final AtomicLong runCount = new AtomicLong(0);
    private final AtomicReference<HeartbeatSnapshot> lastHeartbeat = new AtomicReference<>();

    @Scheduled(initialDelay = 100, fixedRate = 10_000)
    public void recordHeartbeat() {
        long count = runCount.incrementAndGet();
        ThreadInfo threadInfo = ThreadInfo.current();
        lastHeartbeat.set(new HeartbeatSnapshot(count, Instant.now(), threadInfo));
        log.debug("Scheduled heartbeat #{} executed on {} (virtual={})",
                count, threadInfo.threadName(), threadInfo.virtual());
    }

    public HeartbeatSnapshot getLastHeartbeat() {
        return lastHeartbeat.get();
    }

    public record HeartbeatSnapshot(
            long executionCount,
            Instant recordedAt,
            ThreadInfo threadInfo
    ) {
    }
}
