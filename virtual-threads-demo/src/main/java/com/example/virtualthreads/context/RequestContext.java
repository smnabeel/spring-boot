package com.example.virtualthreads.context;

/**
 * Immutable per-request context propagated with Java 25's finalized {@link ScopedValue} (JEP 506).
 *
 * <p>Unlike {@link ThreadLocal}, a {@code ScopedValue} is:
 * <ul>
 *     <li>Immutable within its dynamic scope</li>
 *     <li>Automatically unbound when the lexical scope finishes (no memory leaks)</li>
 *     <li>Lightweight and safe to use across millions of Virtual Threads</li>
 * </ul>
 */
public record RequestContext(
        String requestId,
        String userId,
        String tenant
) {
    public static final ScopedValue<RequestContext> CURRENT = ScopedValue.newInstance();
}
