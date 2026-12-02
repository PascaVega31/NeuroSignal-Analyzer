package neurosignal.classification;

import neurosignal.evaluation.*;
import neurosignal.model.ClassificationResult;

import java.util.*;
import java.util.function.Supplier;

/** Validación cruzada por sujetos de varios clasificadores sobre los mismos pliegues. */
public class ClassificationEvaluator {
    /** perSubject[i] = predicción (fuera de muestra) para todas las épocas del sujeto i. */
    public record Outcome(String name, ClassificationResult result, ConfusionMatrix confusion, ClassificationMetrics metrics,
                          List<Double> foldAccuracies, boolean subjectWise, int[][] perSubject) {}

    /** Con un solo sujeto se usan bloques temporales contiguos y se marca subjectWise = false. */
    public static List<Outcome> evaluate(List<double[][]> X, List<int[]> y, Map<String, Supplier<EEGClassifier>> factories, int folds, long seed) {
        int nSub = X.size();
        Map<String, List<Integer>> truth = new LinkedHashMap<>(), pred = new LinkedHashMap<>();
        Map<String, List<Double>> accs = new LinkedHashMap<>();
        Map<String, int[][]> per = new LinkedHashMap<>();
        for (String k : factories.keySet()) { truth.put(k, new ArrayList<>()); pred.put(k, new ArrayList<>()); accs.put(k, new ArrayList<>()); per.put(k, new int[nSub][]); }

        if (nSub < 2) {
            double[][] Xs = X.get(0); int[] ys = y.get(0); int n = Xs.length, k = Math.max(2, folds);
            for (String key : factories.keySet()) per.get(key)[0] = new int[n];
            for (int fold = 0; fold < k; fold++) {
                int a = fold * n / k, b = (fold + 1) * n / k;
                List<double[][]> xs = new ArrayList<>(); List<int[]> ys2 = new ArrayList<>();
                if (a > 0) { xs.add(Arrays.copyOfRange(Xs, 0, a)); ys2.add(Arrays.copyOfRange(ys, 0, a)); }
                if (b < n) { xs.add(Arrays.copyOfRange(Xs, b, n)); ys2.add(Arrays.copyOfRange(ys, b, n)); }
                for (var e : factories.entrySet()) {
                    EEGClassifier c = e.getValue().get(); c.train(xs, ys2);
                    int[] p = c.predict(Arrays.copyOfRange(Xs, a, b));
                    System.arraycopy(p, 0, per.get(e.getKey())[0], a, p.length);
                    accs.get(e.getKey()).add(collect(ys, a, p, truth.get(e.getKey()), pred.get(e.getKey())));
                }
            }
            return outcomes(factories, truth, pred, accs, per, false);
        }
        for (SubjectSplit sp : CrossValidation.subjectKFold(nSub, folds, seed))
            for (var e : factories.entrySet()) {
                EEGClassifier c = e.getValue().get();
                ModelTrainer.train(c, X, y, sp.train());
                int ok = 0, tot = 0;
                for (int s : sp.test()) {
                    int[] p = c.predict(X.get(s)); per.get(e.getKey())[s] = p;
                    for (int t = 0; t < p.length; t++) {
                        if (y.get(s)[t] < 0) continue;
                        truth.get(e.getKey()).add(y.get(s)[t]); pred.get(e.getKey()).add(p[t]); tot++; if (p[t] == y.get(s)[t]) ok++;
                    }
                }
                accs.get(e.getKey()).add(tot == 0 ? 0 : (double) ok / tot);
            }
        return outcomes(factories, truth, pred, accs, per, true);
    }

    private static double collect(int[] y, int offset, int[] p, List<Integer> t, List<Integer> pr) {
        int ok = 0, tot = 0;
        for (int i = 0; i < p.length; i++) { if (y[offset + i] < 0) continue; t.add(y[offset + i]); pr.add(p[i]); tot++; if (p[i] == y[offset + i]) ok++; }
        return tot == 0 ? 0 : (double) ok / tot;
    }

    private static List<Outcome> outcomes(Map<String, Supplier<EEGClassifier>> f, Map<String, List<Integer>> truth, Map<String, List<Integer>> pred,
                                          Map<String, List<Double>> accs, Map<String, int[][]> per, boolean sw) {
        List<Outcome> out = new ArrayList<>();
        for (String k : f.keySet()) {
            int[] t = truth.get(k).stream().mapToInt(Integer::intValue).toArray(), p = pred.get(k).stream().mapToInt(Integer::intValue).toArray();
            ConfusionMatrix cm = ConfusionMatrix.of(5, t, p);
            out.add(new Outcome(k, new ClassificationResult(k, t, p), cm, new ClassificationMetrics(cm), accs.get(k), sw, per.get(k)));
        }
        return out;
    }
}
