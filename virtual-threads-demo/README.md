# Java 25 Virtual Threads + Spring Boot 4 Demo

A Maven Spring Boot 4 project targeting **Java 25** that clearly demonstrates Virtual Threads in practice—including Spring Boot's built-in virtual thread integration, a side-by-side blocking I/O benchmark, **JEP 506 `ScopedValue`** (finalized in Java 25), **JEP 491 pinning-free `synchronized`**, and `@Async` + `Semaphore` concurrency control.

## What Is Demonstrated

1. **Spring Boot Global Virtual Threads (`spring.threads.virtual.enabled=true`)**
   - Embedded Tomcat HTTP requests run on virtual threads (`GET /api/v1/threads/info`).
   - `@Async` methods run on virtual threads (`vt-async-*`).
   - `@Scheduled` tasks run on virtual threads (`vt-sched-*`, `GET /api/v1/threads/scheduled-heartbeat`).
2. **Platform Thread Pool vs. Virtual Threads Benchmark (`GET /api/v1/threads/benchmark`)**
   - Compares a 16-thread platform pool against `Executors.newVirtualThreadPerTaskExecutor()` across 200 simulated blocking I/O tasks (50ms each).
3. **Java 25 Finalized `ScopedValue` — JEP 506 (`GET /api/v1/threads/scoped-context`)**
   - Propagates immutable `RequestContext` without `ThreadLocal` leaks, demonstrates nested rebinding, and confirms automatic unbinding after scope exit.
4. **Pinning-Free `synchronized` — JEP 491 (`GET /api/v1/threads/synchronized-demo`)**
   - Launches 60 virtual threads that block inside `synchronized` blocks concurrently—proving Java 25 unmounts virtual threads even while holding monitor locks.
5. **`@Async` Fan-Out + `Semaphore` Rate Limiting (`GET /api/v1/threads/fan-out`)**
   - Demonstrates why you **never pool virtual threads**: instead, spawn virtual threads freely via `@Async` and bound access to scarce downstream resources with a `Semaphore`.

## Prerequisites

- **JDK 25** (`JAVA_HOME` pointing to JDK 25)
- **Apache Maven 3.9+** (or STS / Eclipse / IntelliJ Maven import)

## Running Tests & Application

```powershell
# Run all integration tests
mvn test

# Start the Spring Boot application
mvn spring-boot:run
```

Then open **http://localhost:8080/** in your browser for the interactive Virtual Threads Live Playground, or hit any endpoint directly:

- `GET http://localhost:8080/api/v1/threads/info`
- `GET http://localhost:8080/api/v1/threads/benchmark?tasks=200&delayMs=50`
- `GET http://localhost:8080/api/v1/threads/scoped-context?userId=alice&tenant=acme-corp`
- `GET http://localhost:8080/api/v1/threads/synchronized-demo?tasks=60&delayMs=50`
- `GET http://localhost:8080/api/v1/threads/fan-out?items=24&maxConcurrency=6&delayMs=40`
- `GET http://localhost:8080/api/v1/threads/scheduled-heartbeat`
