package neurosignal.numerical.common;

import java.util.LinkedHashMap;
import java.util.Map;

/** Métricas matemáticas y computacionales de una ejecución. */
public class NumericalMetrics {
    private double executionTimeMs;
    private long memoryUsedBytes;
    private double reconstructionError = Double.NaN;
    private int iterations;
    private boolean converged = true;
    private final Map<String, Double> extras = new LinkedHashMap<>();

    public double getExecutionTimeMs() { return executionTimeMs; }
    public void setExecutionTimeMs(double v) { executionTimeMs = v; }
    public long getMemoryUsedBytes() { return memoryUsedBytes; }
    public void setMemoryUsedBytes(long v) { memoryUsedBytes = v; }
    public double getReconstructionError() { return reconstructionError; }
    public void setReconstructionError(double v) { reconstructionError = v; }
    public int getIterations() { return iterations; }
    public void setIterations(int v) { iterations = v; }
    public boolean isConverged() { return converged; }
    public void setConverged(boolean v) { converged = v; }
    public Map<String, Double> getExtras() { return extras; }
    public void putExtra(String k, double v) { extras.put(k, v); }
}
