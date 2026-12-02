package neurosignal.performance;

import neurosignal.testing.T;

public class PerformanceTest {
    public static void testBenchmarkHarness() {
        int[] calls = {0};
        BenchmarkResult r = AlgorithmBenchmark.run("busy", "q", 5, 12, () -> { calls[0]++; double s = 0; for (int i = 0; i < 200000; i++) s += Math.sqrt(i); return s; });
        T.eq(17, calls[0], "calentamiento + ejecuciones"); T.eq(12, r.runs(), "ejecuciones medidas"); T.eq(5, r.warmup(), "calentamiento descartado");
        T.isTrue(r.minMs() <= r.medianMs() && r.medianMs() <= r.maxMs() && r.p95Ms() <= r.maxMs() + 1e-9, "orden de estadísticos"); T.greater(r.medianMs(), 0, "tiempo positivo");
    }
    public static void testComplexityExponent() {
        ComplexityAnalyzer.Scaling s = ComplexityAnalyzer.analyze("cuadrático", new int[]{100, 200, 400, 800}, n -> 1e-3 * n * (double) n);
        T.near(2.0, s.exponent(), 1e-9, "exponente de escalabilidad"); T.near(1.0, s.r2(), 1e-9, "R^2");
        T.near(1.0, ComplexityAnalyzer.analyze("lineal", new int[]{1000, 2000, 4000}, n -> 0.01 * n).exponent(), 1e-9, "exponente lineal");
    }
    public static void testThroughputSpeedupAndMonitor() {
        T.near(100, PerformanceReport.throughput(500, 5000), 1e-9, "throughput = N / T"); T.near(2.5, PerformanceReport.speedup(5, 2), 1e-12, "speedup");
        PerformanceMonitor m = new PerformanceMonitor(); m.measure("a", 10, () -> 1); m.measure("a", 20, () -> 2); m.measure("b", 5, () -> 3);
        T.eq(2, m.aggregated().size(), "agregación por etapa"); T.eq(30, m.aggregated().get(0).epochs(), "épocas sumadas");
    }
    public static void testMemoryMonitorSeesAllocation() {
        long a = MemoryMonitor.allocatedBytes(); double[] big = new double[1_000_000]; long b = MemoryMonitor.allocatedBytes();
        T.greater(b - a, 7_000_000, "asignación medida (>= 8 MB)"); T.isTrue(big.length > 0, "uso");
    }
}
