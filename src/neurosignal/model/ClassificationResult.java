package neurosignal.model;

/** Predicciones de un clasificador frente a la referencia (clases 0..4). */
public record ClassificationResult(String classifierName, int[] truth, int[] predicted) {
    public double accuracy() {
        if (truth.length == 0) return 0;
        int ok = 0; for (int i = 0; i < truth.length; i++) if (truth[i] == predicted[i]) ok++;
        return (double) ok / truth.length;
    }
}
