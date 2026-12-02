package neurosignal.evaluation;

/** Accuracy, precisión, sensibilidad y F1 por clase; promedios macro y ponderado; kappa de Cohen. */
public class ClassificationMetrics {
    public final double accuracy, macroPrecision, macroRecall, macroF1, weightedF1, kappa;
    public final double[] precision, recall, f1; public final int[] support;

    public ClassificationMetrics(ConfusionMatrix c) {
        int n = c.size(), tot = c.total();
        precision = new double[n]; recall = new double[n]; f1 = new double[n]; support = new int[n];
        int correct = 0; double mp = 0, mr = 0, mf = 0, wf = 0, pe = 0; int present = 0;
        for (int k = 0; k < n; k++) {
            int tp = c.get(k, k), fp = c.colSum(k) - tp, fn = c.rowSum(k) - tp;
            correct += tp; support[k] = c.rowSum(k);
            precision[k] = tp + fp == 0 ? 0 : (double) tp / (tp + fp);
            recall[k] = tp + fn == 0 ? 0 : (double) tp / (tp + fn);
            f1[k] = precision[k] + recall[k] == 0 ? 0 : 2 * precision[k] * recall[k] / (precision[k] + recall[k]);
            if (support[k] > 0) { mp += precision[k]; mr += recall[k]; mf += f1[k]; present++; }
            wf += f1[k] * support[k];
            pe += (double) c.rowSum(k) * c.colSum(k);
        }
        accuracy = tot == 0 ? 0 : (double) correct / tot;
        macroPrecision = present == 0 ? 0 : mp / present; macroRecall = present == 0 ? 0 : mr / present; macroF1 = present == 0 ? 0 : mf / present;
        weightedF1 = tot == 0 ? 0 : wf / tot;
        double pExp = tot == 0 ? 0 : pe / ((double) tot * tot);
        kappa = (1 - pExp) < 1e-12 ? 0 : (accuracy - pExp) / (1 - pExp);
    }
}
