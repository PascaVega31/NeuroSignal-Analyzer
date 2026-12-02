package neurosignal.performance;

public final class ExecutionTimer {
    private long start;
    public ExecutionTimer start() { start = System.nanoTime(); return this; }
    public double elapsedMs() { return (System.nanoTime() - start) / 1e6; }
    public static double timeMs(Runnable r) { long t = System.nanoTime(); r.run(); return (System.nanoTime() - t) / 1e6; }
}
