package neurosignal.artifacts;

import java.util.List;

/** Detector de artefactos por época. */
public interface ArtifactDetector {
    record Detection(boolean flagged, double score, String detail) {}
    String name();
    /** Calibración opcional con todas las épocas del registro (estadísticos robustos de referencia). */
    default void calibrate(List<double[]> epochs) {}
    Detection detect(double[] epoch, double fs);
}
