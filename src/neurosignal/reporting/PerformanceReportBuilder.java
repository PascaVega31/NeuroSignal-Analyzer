package neurosignal.reporting;

import neurosignal.application.AnalysisSession;
import neurosignal.performance.*;

import java.util.*;

/** Sección 06: rendimiento computacional (tiempo, memoria, throughput, latencia, escalabilidad, speedup). */
public final class PerformanceReportBuilder {
    private PerformanceReportBuilder() {}

    public static void write(PDFDocumentBuilder b, AnalysisSession s) {
        b.heading1(ReportTemplate.SECTIONS[5]);
        PerformanceReport p = s.performance;
        if (p == null) { b.paragraph("No se ejecutó el benchmarking. Los tiempos instantáneos de la sección 03 son de una única ejecución."); return; }
        b.paragraph("Entorno: " + p.getEnvironment() + ". Cada benchmark descarta ejecuciones de calentamiento de la JVM y reporta mediana, media, desviación y percentil 95 de las ejecuciones medidas. Los valores son calculados por el programa.");
        List<String[]> rows = new ArrayList<>();
        for (BenchmarkResult r : p.getBenchmarks())
            rows.add(new String[]{r.name(), String.format(Locale.ROOT, "%.3f", r.medianMs()), String.format(Locale.ROOT, "%.3f ± %.3f", r.meanMs(), r.stdMs()), String.format(Locale.ROOT, "%.3f", r.p95Ms()),
                    String.format(Locale.ROOT, "%.0f", r.medianAllocBytes() / 1024.0), r.warmup() + "/" + r.runs(), r.qualityLabel().equals("—") ? "-" : String.format(Locale.ROOT, "%.3e", r.qualityValue()) + " (" + r.qualityLabel() + ")"});
        b.table(new String[]{"Método", "Mediana (ms)", "Media ± desv. (ms)", "P95 (ms)", "Mem. (KB)", "Calent./Ejec.", "Error / calidad"}, rows, new double[]{0.16, 0.11, 0.17, 0.09, 0.09, 0.11, 0.27});
        b.image(ReportChartGenerator.timeBars(p), 470);
        b.image(ReportChartGenerator.memBars(p), 470);

        b.heading2("Rendimiento por época del pipeline completo");
        List<String[]> st = new ArrayList<>();
        for (PerformanceMonitor.Entry e : p.getStages())
            st.add(new String[]{e.stage(), String.format(Locale.ROOT, "%.1f", e.ms()), String.format(Locale.ROOT, "%.1f", e.allocBytes() / 1048576.0), String.valueOf(e.epochs()),
                    String.format(Locale.ROOT, "%.1f", e.throughputEpochsPerSec()), String.format(Locale.ROOT, "%.3f", e.latencyMsPerEpoch())});
        if (!st.isEmpty()) { b.table(new String[]{"Etapa", "Tiempo (ms)", "Memoria (MB)", "Épocas", "Throughput (ép/s)", "Latencia (ms/ép)"}, st, new double[]{0.30, 0.13, 0.14, 0.1, 0.17, 0.16}); b.image(ReportChartGenerator.stageTimes(p), 470); }
        b.code("Throughput = N_épocas / T_procesamiento\nSpeedup = T_método_A / T_método_B   (solo con tareas equivalentes)");

        b.heading2("Comparación de eficiencia y speedup");
        Optional<BenchmarkResult> emd = p.find("EMD"), ssa = p.find("SSA"), per = p.find("Periodograma"), mt = p.find("Multitaper"), si = p.find("Simpson"), tr = p.find("Trapecio");
        List<String[]> sp = new ArrayList<>();
        if (emd.isPresent() && ssa.isPresent()) sp.add(new String[]{"EMD vs. SSA (descomposición)", String.format(Locale.ROOT, "%.2f", PerformanceReport.speedup(emd.get().medianMs(), ssa.get().medianMs())), "T_EMD / T_SSA"});
        if (per.isPresent() && mt.isPresent()) sp.add(new String[]{"Multitaper vs. periodograma (espectro)", String.format(Locale.ROOT, "%.2f", PerformanceReport.speedup(mt.get().medianMs(), per.get().medianMs())), "T_MT / T_Per (costo de la menor varianza)"});
        if (si.isPresent() && tr.isPresent()) sp.add(new String[]{"Simpson vs. trapecio (integración)", String.format(Locale.ROOT, "%.2f", PerformanceReport.speedup(si.get().medianMs(), tr.get().medianMs())), "T_Simpson / T_Trapecio"});
        b.table(new String[]{"Comparación", "Speedup", "Definición"}, sp, new double[]{0.42, 0.14, 0.44});

        b.heading2("Escalabilidad");
        List<String[]> sc = new ArrayList<>();
        for (ComplexityAnalyzer.Scaling x : p.getScalings())
            sc.add(new String[]{x.name(), String.format(Locale.ROOT, "%.2f", x.exponent()), String.format(Locale.ROOT, "%.3f", x.r2()), join(x.sizes()), joinD(x.timesMs())});
        b.table(new String[]{"Método", "Exponente p (t ~ N^p)", "R^2", "N", "Tiempos (ms)"}, sc, new double[]{0.14, 0.2, 0.09, 0.22, 0.35});
        b.image(ReportChartGenerator.scalability(p), 470);
    }
    private static String join(int[] a) { StringBuilder sb = new StringBuilder(); for (int i = 0; i < a.length; i++) { if (i > 0) sb.append(", "); sb.append(a[i]); } return sb.toString(); }
    private static String joinD(double[] a) { StringBuilder sb = new StringBuilder(); for (int i = 0; i < a.length; i++) { if (i > 0) sb.append(", "); sb.append(String.format(Locale.ROOT, "%.2f", a[i])); } return sb.toString(); }
}
