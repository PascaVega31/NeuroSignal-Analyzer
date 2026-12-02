package neurosignal.classification;

import java.util.List;

/** Clasificador de secuencias de épocas (clases 0..4). */
public interface EEGClassifier {
    String name();
    void train(List<double[][]> sequences, List<int[]> labels);
    int[] predict(double[][] sequence);
}
