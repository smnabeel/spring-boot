package com.example.virtualthreads.service;

import com.example.virtualthreads.context.RequestContext;
import com.example.virtualthreads.model.ScopedContextResult;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Demonstrates Java 25's finalized {@link ScopedValue} API (JEP 506).
 *
 * <p>Scoped values replace {@link ThreadLocal} for sharing immutable request context
 * down the call stack on Virtual Threads with automatic cleanup and safe nested rebinding.
 */
@Service
public class ScopedContextService {

    public ScopedContextResult demonstrateScopedValue(String userId, String tenant) {
        String requestId = "req-" + UUID.randomUUID().toString().substring(0, 8);
        RequestContext outerContext = new RequestContext(requestId, userId, tenant);

        ScopedSnapshot snapshot = ScopedValue.where(RequestContext.CURRENT, outerContext).call(() -> {
            String outerSummary = readContextFromDeepDownstreamCall("outer-call");

            // Safely rebind the ScopedValue for a nested privileged/system scope.
            // The outer binding is untouched and automatically restored when the inner scope exits.
            RequestContext elevatedContext = new RequestContext(requestId, "system-auditor", tenant);
            String nestedSummary = ScopedValue.where(RequestContext.CURRENT, elevatedContext)
                    .call(() -> readContextFromDeepDownstreamCall("nested-rebound-call"));

            String restoredSummary = readContextFromDeepDownstreamCall("after-nested-scope");
            return new ScopedSnapshot(outerSummary, nestedSummary, restoredSummary);
        });

        // Once the lexical scope exits, the ScopedValue is guaranteed to be unbound.
        boolean boundAfterExit = RequestContext.CURRENT.isBound();
        Thread currentThread = Thread.currentThread();

        return new ScopedContextResult(
                snapshot.outerSummary(),
                snapshot.nestedSummary(),
                snapshot.restoredSummary(),
                boundAfterExit,
                currentThread.isVirtual(),
                currentThread.toString()
        );
    }

    /**
     * Simulates a deep service/repository method that reads context without needing
     * {@link RequestContext} threaded through every method parameter.
     */
    private String readContextFromDeepDownstreamCall(String stage) {
        RequestContext ctx = RequestContext.CURRENT.get();
        return String.format("[%s] requestId=%s, user=%s, tenant=%s (virtual=%s)",
                stage, ctx.requestId(), ctx.userId(), ctx.tenant(), Thread.currentThread().isVirtual());
    }

    private record ScopedSnapshot(
            String outerSummary,
            String nestedSummary,
            String restoredSummary
    ) {
    }
}
