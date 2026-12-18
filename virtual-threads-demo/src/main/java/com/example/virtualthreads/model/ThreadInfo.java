package com.example.virtualthreads.model;

/**
 * Snapshot of the currently executing JVM thread.
 */
public record ThreadInfo(
        String threadName,
        long threadId,
        boolean virtual,
        String threadDetails,
        String javaVersion,
        int availableProcessors
) {
    public static ThreadInfo current() {
        Thread thread = Thread.currentThread();
        return new ThreadInfo(
                thread.getName(),
                thread.threadId(),
                thread.isVirtual(),
                thread.toString(),
                System.getProperty("java.version"),
                Runtime.getRuntime().availableProcessors()
        );
    }
}
