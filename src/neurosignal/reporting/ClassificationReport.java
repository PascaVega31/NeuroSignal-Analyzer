package neurosignal.reporting;

import neurosignal.analysis.SleepPatternAnalyzer.SleepStats;
import neurosignal.application.*;
import neurosignal.classification.ClassificationEvaluator.Outcome;
import neurosignal.model.SleepStage;

import java.util.*;

/** Sección 05: distribución de etapas, hipnograma, matriz de confusión y métricas. */
public final class ClassificationReport {
    private ClassificationReport() {}

    public static void write(PDFDocumentBuilder b, AnalysisSession s) {
        RecordAnalysis ra = s.analysis;
        b.heading1(ReportTemplate.SECTIONS[4]);
        SleepStats st = ra.sleepStats;
        b.heading2("Distribución de etapas del sueño (referencia)");
        if (ra.hasLabels()) {
            List<String[]> rows = new ArrayList<>();
            for (var e : st.stagePct().entrySet()) rows.add(new String[]{e.getKey().label(), String.format(Locale.ROOT, "%.1f %%", e.getValue())});
            b.table(new String[]{"Etapa", "Porcentaje de épocas"}, rows, new double[]{0.4, 0.6});
            b.bullets(List.of(String.format(Locale.ROOT, "Duración analizada: %.1f min; tiempo total de sueño: %.1f min; eficiencia: %.1f %%.", st.recordingMin(), st.totalSleepMin(), st.efficiencyPct()),
                    String.format(Locale.ROOT, "Latencia de sueño: %s min; latencia REM: %s min; vigilia tras el inicio del sueño (WASO): %.1f min; transiciones: %d.", nan(st.sleepLatencyMin()), nan(st.remLatencyMin()), st.wasoMin(), st.transitions())));
        } else { b.paragraph("El registro no contiene anotaciones de etapas: no hay referencia para evaluar la clasificación."); return; }
        if (ra.predictedHMM != null) b.image(ReportChartGenerator.hypnogram(ra, s.config.epochSec), 495);
        if (s.classification == null) { b.paragraph("No se ejecutó la clasificación."); return; }
        boolean sw = s.classification.get(0).subjectWise();
        b.heading2("Evaluación del clasificador");
        b.paragraph(sw ? "Validación cruzada por sujetos (" + s.config.cvFolds + " pliegues sobre " + s.cohort.size() + " sujetos): ningún sujeto aparece a la vez en entrenamiento y prueba, evitando fuga de datos."
                : "ATENCIÓN: solo hay un sujeto, por lo que se usó validación cruzada por bloques temporales contiguos (no por sujetos). Las métricas pueden ser optimistas; para una evaluación válida se requieren varios sujetos.");
        for (Outcome o : s.classification) b.image(ReportChartGenerator.confusion(o), 300);
        List<String[]> cmp = new ArrayList<>();
        for (Outcome o : s.classification) cmp.add(new String[]{o.name(), pct(o.metrics().accuracy), pct(o.metrics().macroPrecision), pct(o.metrics().macroRecall), pct(o.metrics().macroF1), pct(o.metrics().weightedF1), String.format(Locale.ROOT, "%.3f", o.metrics().kappa)});
        b.table(new String[]{"Clasificador", "Accuracy", "Precision (macro)", "Recall (macro)", "F1 (macro)", "F1 (pond.)", "Kappa"}, cmp, new double[]{0.25, 0.11, 0.14, 0.13, 0.11, 0.13, 0.13});
        String[] names = SleepStage.classNames();
        for (Outcome o : s.classification) {
            b.heading2("Métricas por etapa - " + o.name());
            List<String[]> rows = new ArrayList<>();
            for (int k = 0; k < 5; k++) rows.add(new String[]{names[k], pct(o.metrics().precision[k]), pct(o.metrics().recall[k]), pct(o.metrics().f1[k]), String.valueOf(o.metrics().support[k])});
            b.table(new String[]{"Etapa", "Precision", "Recall", "F1-score", "Épocas (soporte)"}, rows, null);
        }
        b.paragraph("Accuracy = correctas / total; Precision = TP/(TP+FP); Recall = TP/(TP+FN); F1 = 2PR/(P+R); los promedios macro no ponderan por clase y los ponderados lo hacen por soporte. Los errores por etapa pueden leerse en las filas de la matriz de confusión.");
    }
    static String pct(double v) { return String.format(Locale.ROOT, "%.1f %%", 100 * v); }
    static String nan(double v) { return Double.isNaN(v) ? "n/d" : String.format(Locale.ROOT, "%.1f", v); }
}
