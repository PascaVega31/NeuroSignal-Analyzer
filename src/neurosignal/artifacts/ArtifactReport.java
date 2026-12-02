package neurosignal.artifacts;

import neurosignal.model.EEGSegment;

import java.util.*;

/** Calidad por época. No se elimina nada: solo se marca. */
public class ArtifactReport {
    public enum Quality { ACCEPTABLE("Calidad aceptable"), POSSIBLE("Posible artefacto"), INSUFFICIENT("Calidad insuficiente");
        private final String text; Quality(String t) { text = t; } public String text() { return text; } }

    private final List<String> detectorNames = new ArrayList<>();
    private final Quality[] quality;
    private final boolean[][] flags;   // [epoch][detector]
    private final double[][] scores;

    private ArtifactReport(List<String> names, Quality[] q, boolean[][] f, double[][] s) {
        detectorNames.addAll(names); quality = q; flags = f; scores = s;
    }

    public static ArtifactReport analyze(List<EEGSegment> segments, List<ArtifactDetector> detectors) {
        List<double[]> data = new ArrayList<>();
        for (EEGSegment s : segments) data.add(s.data());
        for (ArtifactDetector d : detectors) d.calibrate(data);
        int n = segments.size(), m = detectors.size();
        Quality[] q = new Quality[n]; boolean[][] f = new boolean[n][m]; double[][] sc = new double[n][m];
        for (int e = 0; e < n; e++) {
            int cnt = 0;
            for (int j = 0; j < m; j++) {
                ArtifactDetector.Detection d = detectors.get(j).detect(segments.get(e).data(), segments.get(e).fs());
                f[e][j] = d.flagged(); sc[e][j] = d.score(); if (d.flagged()) cnt++;
            }
            q[e] = cnt == 0 ? Quality.ACCEPTABLE : (cnt == 1 ? Quality.POSSIBLE : Quality.INSUFFICIENT);
        }
        List<String> names = new ArrayList<>();
        for (ArtifactDetector d : detectors) names.add(d.name());
        return new ArtifactReport(names, q, f, sc);
    }

    public int numEpochs() { return quality.length; }
    public Quality quality(int e) { return quality[e]; }
    public List<String> detectorNames() { return detectorNames; }
    public boolean flagged(int e, int det) { return flags[e][det]; }
    public double score(int e, int det) { return scores[e][det]; }
    public int count(Quality q) { int c = 0; for (Quality x : quality) if (x == q) c++; return c; }
    public double fraction(Quality q) { return quality.length == 0 ? 0 : (double) count(q) / quality.length; }
    public int flaggedBy(int det) { int c = 0; for (boolean[] r : flags) if (r[det]) c++; return c; }

    /** Compara con una referencia booleana de artefactos (true = artefacto): {precisión, sensibilidad, F1}. */
    public double[] compareWithReference(boolean[] reference) {
        int tp = 0, fp = 0, fn = 0;
        for (int e = 0; e < Math.min(reference.length, quality.length); e++) {
            boolean pred = quality[e] != Quality.ACCEPTABLE;
            if (pred && reference[e]) tp++; else if (pred) fp++; else if (reference[e]) fn++;
        }
        double p = tp + fp == 0 ? 0 : (double) tp / (tp + fp), r = tp + fn == 0 ? 0 : (double) tp / (tp + fn);
        return new double[]{p, r, p + r == 0 ? 0 : 2 * p * r / (p + r)};
    }

    public String summary() {
        return String.format("%d épocas: %d aceptables (%.1f%%), %d posibles artefactos (%.1f%%), %d insuficientes (%.1f%%)",
                quality.length, count(Quality.ACCEPTABLE), 100 * fraction(Quality.ACCEPTABLE), count(Quality.POSSIBLE),
                100 * fraction(Quality.POSSIBLE), count(Quality.INSUFFICIENT), 100 * fraction(Quality.INSUFFICIENT));
    }
}
