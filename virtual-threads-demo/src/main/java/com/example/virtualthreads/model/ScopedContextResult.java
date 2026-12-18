package com.example.virtualthreads.model;

/**
 * Result of demonstrating Java 25 finalized ScopedValue (JEP 506) with Virtual Threads.
 */
public record ScopedContextResult(
        String outerContextSummary,
        String nestedReboundContextSummary,
        String restoredOuterContextSummary,
        boolean boundAfterScopeExit,
        boolean executedOnVirtualThread,
        String threadDetails
) {
}
