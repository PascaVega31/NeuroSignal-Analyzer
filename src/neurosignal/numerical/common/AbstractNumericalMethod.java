package neurosignal.numerical.common;

import neurosignal.performance.MemoryMonitor;

/** Plantilla: mide tiempo y memoria asignada alrededor de compute(). */
public abstract class AbstractNumericalMethod<I, O> implements NumericalMethod<I, O> {
    protected NumericalMetrics metrics = new NumericalMetrics();

    protected abstract O compute(I input);

    @Override public final O execute(I input) {
        metrics = new NumericalMetrics();
        long m0 = MemoryMonitor.allocatedBytes();
        long t0 = System.nanoTime();
        O out = compute(input);
        long t1 = System.nanoTime();
        long m1 = MemoryMonitor.allocatedBytes();
        metrics.setExecutionTimeMs((t1 - t0) / 1e6);
        metrics.setMemoryUsedBytes(Math.max(0, m1 - m0));
        return out;
    }
    @Override public NumericalMetrics getMetrics() { return metrics; }
    @Override public void reset() { metrics = new NumericalMetrics(); }
}
