package neurosignal.performance;

import java.util.*;

/** Contenedor de resultados de rendimiento para informes. */
public class PerformanceReport {
    private final String environment;
    private final List<BenchmarkResult> benchmarks = new ArrayList<>();
    private final List<ComplexityAnalyzer.Scaling> scalings = new ArrayList<>();
    private final List<PerformanceMonitor.Entry> stages = new ArrayList<>();
    private int epochsProcessed;

    public PerformanceReport(String environment) { this.environment = environment; }
    public String getEnvironment() { return environment; }
    public List<BenchmarkResult> getBenchmarks() { return benchmarks; }
    public List<ComplexityAnalyzer.Scaling> getScalings() { return scalings; }
    public List<PerformanceMonitor.Entry> getStages() { return stages; }
    public int getEpochsProcessed() { return epochsProcessed; }
    public void setEpochsProcessed(int n) { epochsProcessed = n; }

    public static double throughput(int epochs, double ms) { return ms <= 0 ? 0 : epochs / (ms / 1000.0); }
    /** Speedup = T_A / T_B (solo con tareas equivalentes). */
    public static double speedup(double timeA, double timeB) { return timeB <= 0 ? Double.NaN : timeA / timeB; }
    public Optional<BenchmarkResult> find(String name) { return benchmarks.stream().filter(b -> b.name().equals(name)).findFirst(); }
}
