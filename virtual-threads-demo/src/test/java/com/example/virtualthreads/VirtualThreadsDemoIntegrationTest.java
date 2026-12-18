package com.example.virtualthreads;

import com.example.virtualthreads.model.BenchmarkResult;
import com.example.virtualthreads.model.FanOutResult;
import com.example.virtualthreads.model.ScopedContextResult;
import com.example.virtualthreads.model.SynchronizedDemoResult;
import com.example.virtualthreads.model.ThreadInfo;
import com.example.virtualthreads.service.ScheduledHeartbeatService.HeartbeatSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class VirtualThreadsDemoIntegrationTest {

    @LocalServerPort
    private int port;

    private RestClient restClient;

    @BeforeEach
    void setUp() {
        this.restClient = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void tomcatHandlesHttpRequestsOnVirtualThreads() {
        ThreadInfo info = restClient.get()
                .uri("/api/v1/threads/info?simulateIoMs=10")
                .retrieve()
                .body(ThreadInfo.class);

        assertThat(info).isNotNull();
        assertThat(info.virtual())
                .as("Tomcat HTTP request thread should be a Virtual Thread")
                .isTrue();
        assertThat(info.javaVersion()).startsWith("25");
    }

    @Test
    void virtualThreadsOutperformBoundedPlatformPoolForBlockingIo() {
        BenchmarkResult result = restClient.get()
                .uri("/api/v1/threads/benchmark?tasks=128&delayMs=30")
                .retrieve()
                .body(BenchmarkResult.class);

        assertThat(result).isNotNull();
        assertThat(result.taskCount()).isEqualTo(128);
        assertThat(result.allVirtualTasksVerified()).isTrue();
        assertThat(result.virtualDurationMs())
                .as("Virtual threads should be faster than the 16-thread platform pool")
                .isLessThan(result.platformDurationMs());
        assertThat(result.speedupFactor()).isGreaterThan(1.5);
    }

    @Test
    void scopedValuePropagatesRebindsAndUnbindsAutomatically() {
        ScopedContextResult result = restClient.get()
                .uri("/api/v1/threads/scoped-context?userId=alice&tenant=acme")
                .retrieve()
                .body(ScopedContextResult.class);

        assertThat(result).isNotNull();
        assertThat(result.executedOnVirtualThread()).isTrue();
        assertThat(result.outerContextSummary()).contains("user=alice", "tenant=acme", "virtual=true");
        assertThat(result.nestedReboundContextSummary()).contains("user=system-auditor", "tenant=acme");
        assertThat(result.restoredOuterContextSummary()).contains("user=alice", "tenant=acme");
        assertThat(result.boundAfterScopeExit())
                .as("ScopedValue must automatically unbind after leaving its lexical scope")
                .isFalse();
    }

    @Test
    void synchronizedBlocksDoNotPinCarrierThreadsInJava25() {
        int tasks = Math.max(40, Runtime.getRuntime().availableProcessors() * 3);

        SynchronizedDemoResult result = restClient.get()
                .uri("/api/v1/threads/synchronized-demo?tasks={tasks}&delayMs=60", tasks)
                .retrieve()
                .body(SynchronizedDemoResult.class);

        assertThat(result).isNotNull();
        assertThat(result.allVirtualTasksVerified()).isTrue();
        assertThat(result.maxConcurrentInsideSynchronized())
                .as("JEP 491 should allow more virtual threads blocking inside synchronized than CPU cores")
                .isGreaterThan(result.availableProcessors());
    }

    @Test
    void asyncFanOutRunsOnVirtualThreadsAndRespectsSemaphoreLimit() {
        FanOutResult result = restClient.get()
                .uri("/api/v1/threads/fan-out?items=20&maxConcurrency=5&delayMs=25")
                .retrieve()
                .body(FanOutResult.class);

        assertThat(result).isNotNull();
        assertThat(result.totalItems()).isEqualTo(20);
        assertThat(result.allTasksRanOnVirtualThreads()).isTrue();
        assertThat(result.maxObservedConcurrency())
                .as("Semaphore must cap downstream concurrency")
                .isGreaterThanOrEqualTo(1)
                .isLessThanOrEqualTo(5);
        assertThat(result.sampleOutcomes())
                .isNotEmpty()
                .allSatisfy(item -> {
                    assertThat(item.virtual()).isTrue();
                    assertThat(item.threadName()).startsWith("vt-async-");
                });
    }

    @Test
    void scheduledTaskRunsOnVirtualThread() {
        HeartbeatSnapshot snapshot = restClient.get()
                .uri("/api/v1/threads/scheduled-heartbeat")
                .retrieve()
                .body(HeartbeatSnapshot.class);

        assertThat(snapshot).isNotNull();
        assertThat(snapshot.executionCount()).isGreaterThanOrEqualTo(1);
        assertThat(snapshot.threadInfo().virtual()).isTrue();
    }
}
