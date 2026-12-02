package neurosignal.performance;

import java.util.function.Supplier;

/**
 * Harness de benchmarking: calentamiento de la JVM descartado + ejecuciones medidas, con mediana/media/desviación.
 * La consistencia del enfoque sigue las recomendaciones de JMH (warm-up, iteraciones, consumo del resultado),
 * pero sin depender de la librería. Para microbenchmarks rigurosos puede migrarse a JMH.
 */
public final class AlgorithmBenchmark {
    private static volatile Object sink;
    private AlgorithmBenchmark() {}

    /** @param body ejecuta el algoritmo y devuelve un valor de calidad (p. ej., error) que se registra y evita la eliminación por el JIT. */
    public static BenchmarkResult run(String name, String qualityLabel, int warmup, int runs, Supplier<Double> body) {
        double q = 0;
        for (int i = 0; i < warmup; i++) { Object o = body.get(); sink = o; }
        double[] ms = new double[runs], alloc = new double[runs];
        for (int i = 0; i < runs; i++) {
            long m0 = MemoryMonitor.allocatedBytes(), t0 = System.nanoTime();
            Double v = body.get();
            long t1 = System.nanoTime(), m1 = MemoryMonitor.allocatedBytes();
            ms[i] = (t1 - t0) / 1e6; alloc[i] = Math.max(0, m1 - m0);
            q = v == null ? Double.NaN : v; sink = v;
        }
        return BenchmarkResult.of(name, warmup, ms, alloc, q, qualityLabel);
    }

    public static String environment() {
        return "Java " + System.getProperty("java.version") + " (" + System.getProperty("java.vm.name") + "), " + System.getProperty("os.name") + " "
                + System.getProperty("os.arch") + ", " + Runtime.getRuntime().availableProcessors() + " núcleos, heap máx "
                + Runtime.getRuntime().maxMemory() / (1024 * 1024) + " MB";
    }
}
