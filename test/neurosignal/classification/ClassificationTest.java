package neurosignal.classification;

import neurosignal.evaluation.*;
import neurosignal.testing.T;

import java.util.*;
import java.util.function.Supplier;

public class ClassificationTest {
    /** Ejemplo clásico (Wikipedia): Healthy/Fever con observaciones normal, cold, dizzy => Healthy, Healthy, Fever. */
    public static void testViterbiKnownExample() {
        double[] pi = {0.6, 0.4}; double[][] A = {{0.7, 0.3}, {0.4, 0.6}}; double[][] B = {{0.5, 0.4, 0.1}, {0.1, 0.3, 0.6}}; int[] obs = {0, 1, 2};
        double[] lp = {Math.log(pi[0]), Math.log(pi[1])}; double[][] la = new double[2][2], lb = new double[3][2];
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) la[i][j] = Math.log(A[i][j]);
        for (int t = 0; t < 3; t++) for (int s = 0; s < 2; s++) lb[t][s] = Math.log(B[s][obs[t]]);
        Viterbi.Result r = Viterbi.decode(lp, la, lb);
        T.isTrue(Arrays.equals(new int[]{0, 0, 1}, r.path()), "secuencia óptima Healthy,Healthy,Fever");
        T.near(0.01512, Math.exp(r.logProbability()), 1e-9, "probabilidad de la secuencia óptima");
    }
    public static void testViterbiMatchesBruteForce() {
        Random rnd = new Random(8);
        for (int trial = 0; trial < 20; trial++) {
            int S = 3, Tn = 6; double[] pi = new double[S]; double[][] A = new double[S][S], lb = new double[Tn][S];
            for (int i = 0; i < S; i++) pi[i] = Math.log(rnd.nextDouble() + 0.05);
            for (int i = 0; i < S; i++) for (int j = 0; j < S; j++) A[i][j] = Math.log(rnd.nextDouble() + 0.05);
            for (int t = 0; t < Tn; t++) for (int s = 0; s < S; s++) lb[t][s] = Math.log(rnd.nextDouble() + 0.05);
            double best = Double.NEGATIVE_INFINITY; int[] bestPath = null; int total = (int) Math.pow(S, Tn);
            for (int code = 0; code < total; code++) {
                int[] p = new int[Tn]; int c = code; for (int t = 0; t < Tn; t++) { p[t] = c % S; c /= S; }
                double v = pi[p[0]] + lb[0][p[0]]; for (int t = 1; t < Tn; t++) v += A[p[t - 1]][p[t]] + lb[t][p[t]];
                if (v > best) { best = v; bestPath = p; }
            }
            Viterbi.Result r = Viterbi.decode(pi, A, lb);
            T.near(best, r.logProbability(), 1e-9, "log-probabilidad óptima (prueba " + trial + ")"); T.isTrue(Arrays.equals(bestPath, r.path()), "ruta óptima (prueba " + trial + ")");
        }
    }

    static List<double[][]> simulate(int subjects, int len, long seed, double[][] A, double[][] means, double sd, List<int[]> labels) {
        Random r = new Random(seed); List<double[][]> X = new ArrayList<>();
        for (int s = 0; s < subjects; s++) {
            int[] y = new int[len]; double[][] x = new double[len][2]; int cur = r.nextInt(5);
            for (int t = 0; t < len; t++) {
                y[t] = cur; for (int d = 0; d < 2; d++) x[t][d] = means[cur][d] + sd * r.nextGaussian();
                double u = r.nextDouble(), acc = 0; for (int j = 0; j < 5; j++) { acc += A[cur][j]; if (u < acc) { cur = j; break; } }
            }
            X.add(x); labels.add(y);
        }
        return X;
    }
    static double[][] sticky() { double[][] A = new double[5][5]; for (int i = 0; i < 5; i++) { Arrays.fill(A[i], 0.025); A[i][i] = 0.9; } return A; }
    static double[][] MEANS = {{0, 0}, {1.2, 0}, {0, 1.2}, {1.2, 1.2}, {2.4, 0.6}};

    public static void testHmmRecoversStatesAndBeatsBaseline() {
        List<int[]> ytr = new ArrayList<>(), yte = new ArrayList<>();
        List<double[][]> Xtr = simulate(6, 300, 1, sticky(), MEANS, 0.8, ytr), Xte = simulate(3, 300, 2, sticky(), MEANS, 0.8, yte);
        HiddenMarkovModel hmm = new HiddenMarkovModel(); hmm.train(Xtr, ytr); BaselineClassifier base = new BaselineClassifier(); base.train(Xtr, ytr);
        double ah = 0, ab = 0; int n = 0;
        for (int s = 0; s < Xte.size(); s++) { int[] ph = hmm.predict(Xte.get(s)), pb = base.predict(Xte.get(s)); for (int t = 0; t < ph.length; t++) { if (ph[t] == yte.get(s)[t]) ah++; if (pb[t] == yte.get(s)[t]) ab++; n++; } }
        ah /= n; ab /= n; T.greater(ah, 0.85, "exactitud del HMM en secuencias sintéticas"); T.greater(ah, ab + 0.03, "el HMM supera al clasificador época a época");
        double[][] A = hmm.transitionMatrix(); for (int i = 0; i < 5; i++) T.near(0.9, A[i][i], 0.06, "diagonal de la matriz de transición aprendida");
    }
    public static void testPosteriorsAreProbabilities() {
        List<int[]> y = new ArrayList<>(); List<double[][]> X = simulate(4, 200, 3, sticky(), MEANS, 0.8, y); HiddenMarkovModel h = new HiddenMarkovModel(); h.train(X, y);
        double[][] g = h.posteriors(X.get(0)); for (double[] r : g) { double s = 0; for (double v : r) { T.isTrue(v >= 0 && v <= 1 + 1e-9, "probabilidad en [0,1]"); s += v; } T.near(1, s, 1e-9, "suma de posteriores"); }
    }
    public static void testConfusionMatrixAndMetrics() {
        int[] t = {0, 0, 0, 1, 1, 2, 2, 2, 2, 3}, p = {0, 0, 1, 1, 1, 2, 2, 0, 2, 3}; ConfusionMatrix cm = ConfusionMatrix.of(5, t, p); ClassificationMetrics m = new ClassificationMetrics(cm);
        T.eq(10, cm.total(), "total"); T.near(0.8, m.accuracy, 1e-12, "accuracy"); T.near(2.0 / 3, m.precision[0], 1e-12, "precision W"); T.near(2.0 / 3, m.recall[0], 1e-12, "recall W");
        T.near(2 * (2.0 / 3) * (2.0 / 3) / (4.0 / 3), m.f1[0], 1e-12, "F1 W"); T.near(2.0 / 3, m.precision[1], 1e-12, "precision N1 (2 de 3 predichas)"); T.near(1.0, m.recall[1], 1e-12, "recall N1");
        T.near((m.f1[0] + m.f1[1] + m.f1[2] + m.f1[3]) / 4, m.macroF1, 1e-12, "F1 macro (clases presentes)"); T.near((m.f1[0] * 3 + m.f1[1] * 2 + m.f1[2] * 4 + m.f1[3]) / 10, m.weightedF1, 1e-12, "F1 ponderado");
    }
    public static void testSubjectSplitPreventsLeakage() {
        boolean thrown = false; try { new SubjectSplit(List.of(0, 1, 2), List.of(2, 3)); } catch (IllegalStateException e) { thrown = true; } T.isTrue(thrown, "debe rechazar sujetos en train y test");
        for (SubjectSplit s : CrossValidation.subjectKFold(10, 5, 1)) { Set<Integer> a = new HashSet<>(s.train()); for (int x : s.test()) T.isTrue(!a.contains(x), "fuga"); T.eq(10, s.train().size() + s.test().size(), "partición completa"); }
        Set<Integer> all = new HashSet<>(); for (SubjectSplit s : CrossValidation.subjectKFold(10, 5, 1)) all.addAll(s.test()); T.eq(10, all.size(), "cada sujeto se prueba exactamente una vez");
    }
    public static void testSubjectWiseEvaluator() {
        List<int[]> y = new ArrayList<>(); List<double[][]> X = simulate(6, 250, 5, sticky(), MEANS, 0.8, y); Map<String, Supplier<EEGClassifier>> f = new LinkedHashMap<>(); f.put("base", BaselineClassifier::new); f.put("hmm", HiddenMarkovModel::new);
        List<ClassificationEvaluator.Outcome> out = ClassificationEvaluator.evaluate(X, y, f, 3, 1);
        T.isTrue(out.get(0).subjectWise(), "validación por sujetos"); T.eq(6 * 250, out.get(0).confusion().total(), "todas las épocas evaluadas fuera de muestra"); T.greater(out.get(1).metrics().accuracy, out.get(0).metrics().accuracy, "HMM > base");
    }
}
