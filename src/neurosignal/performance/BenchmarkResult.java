package neurosignal.performance;

import neurosignal.util.Stats;

/** Estadísticos de tiempo (ms) y memoria asignada (bytes) de un benchmark. */
public record BenchmarkResult(String name, int warmup, int runs, double medianMs, double meanMs, double stdMs, double minMs,
                              double maxMs, double p95Ms, long medianAllocBytes, double qualityValue, String qualityLabel) {
    public static BenchmarkResult of(String name, int warmup, double[] ms, double[] alloc, double q, String ql) {
        return new BenchmarkResult(name, warmup, ms.length, Stats.median(ms), Stats.mean(ms), Stats.std(ms), Stats.min(ms), Stats.max(ms),
                Stats.percentile(ms, 95), (long) Stats.median(alloc), q, ql);
    }
}
