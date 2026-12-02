package neurosignal.performance;

import java.lang.management.ManagementFactory;

/** Medición de memoria: bytes asignados por el hilo actual (preciso) y heap usado. */
public final class MemoryMonitor {
    private static final com.sun.management.ThreadMXBean TMX;
    static {
        com.sun.management.ThreadMXBean t = null;
        try {
            var b = ManagementFactory.getThreadMXBean();
            if (b instanceof com.sun.management.ThreadMXBean x && x.isThreadAllocatedMemorySupported()) { t = x; }
        } catch (Throwable ignored) { }
        TMX = t;
    }
    private MemoryMonitor() {}

    public static long allocatedBytes() { return TMX == null ? usedHeap() : TMX.getThreadAllocatedBytes(Thread.currentThread().threadId()); }
    public static long usedHeap() { Runtime r = Runtime.getRuntime(); return r.totalMemory() - r.freeMemory(); }
    public static long maxHeap() { return Runtime.getRuntime().maxMemory(); }
}
