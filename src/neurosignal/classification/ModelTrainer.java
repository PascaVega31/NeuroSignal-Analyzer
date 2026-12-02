package neurosignal.classification;

import java.util.*;

/** Entrena clasificadores con un conjunto de sujetos (cada sujeto = una secuencia de épocas). */
public final class ModelTrainer {
    private ModelTrainer() {}
    public static void train(EEGClassifier c, List<double[][]> X, List<int[]> y, Collection<Integer> subjects) {
        List<double[][]> xs = new ArrayList<>(); List<int[]> ys = new ArrayList<>();
        for (int i : subjects) { xs.add(X.get(i)); ys.add(y.get(i)); }
        c.train(xs, ys);
    }
}
