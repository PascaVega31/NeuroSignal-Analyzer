package neurosignal.numerical.integration;

import neurosignal.numerical.common.NumericalResult;

import java.util.*;

public record IntegrationResult(String method, double value, int intervals, double h, double errorEstimate) implements NumericalResult {
    @Override public String getMethodName() { return method; }
    @Override public Map<String, Double> summary() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("value", value); m.put("intervals", (double) intervals); m.put("h", h); m.put("error_estimate", errorEstimate);
        return m;
    }
}
