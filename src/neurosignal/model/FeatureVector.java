package neurosignal.model;

/** Vector de características de una época. */
public record FeatureVector(int epochIndex, String[] names, double[] values) {}
