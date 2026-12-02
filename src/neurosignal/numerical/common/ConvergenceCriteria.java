package neurosignal.numerical.common;

/** Criterios de parada configurables (tolerancia SD de Huang, iteraciones de sifting, máx. de IMF). */
public record ConvergenceCriteria(double tolerance, int maxIterations, int maxComponents) {
    public static ConvergenceCriteria defaults() { return new ConvergenceCriteria(0.2, 100, 10); }
}
