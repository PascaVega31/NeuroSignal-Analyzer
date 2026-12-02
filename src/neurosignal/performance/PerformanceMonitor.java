package neurosignal.performance;

import java.util.*;

/** Registro de tiempos y memoria por etapa del procesamiento. */
public class PerformanceMonitor {
    public record Entry(String stage, double ms, long allocBytes, int epochs) {
        public double throughputEpochsPerSec() { return ms <= 0 ? 0 : epochs / (ms / 1000.0); }
        public double latencyMsPerEpoch() { return epochs == 0 ? 0 : ms / epochs; }
    }
    private final List<Entry> entries = new ArrayList<>();
    public synchronized void record(String stage, double ms, long alloc, int epochs) { entries.add(new Entry(stage, ms, alloc, epochs)); }
    public synchronized List<Entry> entries() { return new ArrayList<>(entries); }
    /** Agrega las entradas por etapa (suma de tiempos, memoria y épocas de todos los registros). */
    public synchronized List<Entry> aggregated() {
        Map<String, double[]> m = new LinkedHashMap<>();
        for (Entry e : entries) { double[] a = m.computeIfAbsent(e.stage(), k -> new double[3]); a[0] += e.ms(); a[1] += e.allocBytes(); a[2] += e.epochs(); }
        List<Entry> out = new ArrayList<>();
        m.forEach((k, a) -> out.add(new Entry(k, a[0], (long) a[1], (int) a[2])));
        return out;
    }
    public synchronized void clear() { entries.clear(); }

    /** Ejecuta r midiendo tiempo y memoria. */
    public <T> T measure(String stage, int epochs, java.util.function.Supplier<T> r) {
        long m0 = MemoryMonitor.allocatedBytes(), t0 = System.nanoTime();
        T v = r.get();
        record(stage, (System.nanoTime() - t0) / 1e6, Math.max(0, MemoryMonitor.allocatedBytes() - m0), epochs);
        return v;
    }
}
