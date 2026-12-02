package neurosignal.reporting;

import neurosignal.application.AnalysisSession;
import neurosignal.artifacts.ArtifactReport;
import neurosignal.classification.ClassificationEvaluator.Outcome;
import neurosignal.numerical.comparison.ComparisonResult;
import neurosignal.performance.*;

import java.util.*;

/** Sección 07: conclusiones generadas a partir de los números medidos (nada introducido a mano). */
public final class ConclusionsReport {
    private ConclusionsReport() {}

    public static void write(PDFDocumentBuilder b, AnalysisSession s) {
        b.heading1(ReportTemplate.SECTIONS[6]);
        List<String> best = new ArrayList<>();
        if (!s.comparisons.isEmpty()) {
            ComparisonResult d = s.comparisons.get(0);
            best.add(String.format(Locale.ROOT, "Descomposición: %s fue más rápido (EMD %.2f ms vs. SSA %.2f ms en la época analizada); EMD reconstruye con error %.1e, SSA con %d componentes (99 %% de energía) alcanza error %.1e.",
                    d.value("emd_time_ms") < d.value("ssa_time_ms") ? "EMD" : "SSA", d.value("emd_time_ms"), d.value("ssa_time_ms"), d.value("emd_err"), (int) d.value("ssa_components_99"), d.value("ssa_err_99")));
        }
        if (s.comparisons.size() > 1) {
            ComparisonResult sp = s.comparisons.get(1);
            best.add(String.format(Locale.ROOT, "Estimación espectral: el multitaper obtuvo rugosidad %.3f frente a %.3f del periodograma rectangular, y fuga espectral de %.1f dB frente a %.1f dB; el periodograma es %s.",
                    sp.value("rough_mt"), sp.value("rough_per"), sp.value("leak_mt"), sp.value("leak_per"), sp.value("time_per") < sp.value("time_mt") ? "más barato computacionalmente" : "no más barato"));
        }
        if (s.comparisons.size() > 2) {
            ComparisonResult ig = s.comparisons.get(2);
            best.add(String.format(Locale.ROOT, "Integración: error medio frente a integrales analíticas de %.2e (Simpson) y %.2e (trapecio).", ig.value("analytic_err_simpson"), ig.value("analytic_err_trap")));
        }
        if (s.classification != null) {
            Outcome bo = Collections.max(s.classification, Comparator.comparingDouble(o -> o.metrics().macroF1));
            StringBuilder sb = new StringBuilder("Clasificación: ");
            for (Outcome o : s.classification) sb.append(String.format(Locale.ROOT, "%s accuracy %.1f %%, F1 macro %.3f; ", o.name(), 100 * o.metrics().accuracy, o.metrics().macroF1));
            sb.append("mejor F1 macro: ").append(bo.name()).append(".");
            best.add(sb.toString());
        }
        PerformanceReport p = s.performance;
        if (p != null && !p.getBenchmarks().isEmpty()) {
            BenchmarkResult slow = Collections.max(p.getBenchmarks(), Comparator.comparingDouble(BenchmarkResult::medianMs)), fast = Collections.min(p.getBenchmarks(), Comparator.comparingDouble(BenchmarkResult::medianMs));
            best.add(String.format(Locale.ROOT, "Rendimiento: ejecución más costosa por llamada: %s (%.2f ms); la más barata: %s (%.3f ms).", slow.name(), slow.medianMs(), fast.name(), fast.medianMs()));
        }
        b.heading2("Interpretación y método con mejor desempeño por criterio");
        b.bullets(best);
        b.heading2("Calidad de la señal");
        ArtifactReport ar = s.analysis.artifacts;
        b.paragraph(String.format(Locale.ROOT, "Se marcaron %.1f %% de las épocas como posible artefacto o calidad insuficiente en el canal %s. Estas épocas se conservaron en el análisis.", 100 * (1 - ar.fraction(ArtifactReport.Quality.ACCEPTABLE)), s.analysis.channelLabels.get(0)));
        b.heading2("Limitaciones");
        List<String> lim = new ArrayList<>(List.of(
                "Las comparaciones de una sola época son ilustrativas; las conclusiones de rendimiento provienen de ejecuciones repetidas con calentamiento y dependen del hardware y de la JVM.",
                "Los umbrales de artefactos y los parámetros de EMD/SSA/multitaper son configurables y no están optimizados clínicamente.",
                "El HMM usa emisiones gaussianas de covarianza diagonal con entrenamiento supervisado; un clasificador más expresivo podría mejorar F1, especialmente en N1.",
                ReportTemplate.DISCLAIMER));
        if (s.classification != null && !s.classification.get(0).subjectWise()) lim.add(0, "La evaluación de clasificación se hizo con un único sujeto (bloques temporales), por lo que no es una validación por sujetos.");
        if (s.analysis.record.getSource().startsWith("synthetic")) lim.add(0, "Los datos son SINTÉTICOS (generados por el programa): sirven para validar el funcionamiento, no representan fisiología real ni resultados sobre Sleep-EDF.");
        b.bullets(lim);
    }
}
