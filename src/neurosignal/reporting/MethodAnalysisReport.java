package neurosignal.reporting;

import neurosignal.application.*;
import neurosignal.artifacts.ArtifactReport;
import neurosignal.model.*;
import neurosignal.numerical.emd.EMDResult;

import java.util.*;

/** Secciones 01 (registro), 02 (preprocesamiento) y 03 (métodos numéricos). */
public final class MethodAnalysisReport {
    private MethodAnalysisReport() {}

    public static void recordSection(PDFDocumentBuilder b, AnalysisSession s) {
        RecordAnalysis ra = s.analysis; EEGRecord r = ra.record;
        b.heading1(ReportTemplate.SECTIONS[0]);
        List<String[]> rows = new ArrayList<>();
        rows.add(new String[]{"Identificador", r.getId()});
        rows.add(new String[]{"Origen / base de datos", r.getSource() + "  (Sleep-EDF Expanded o datos sintéticos)"});
        rows.add(new String[]{"Información del paciente", r.getPatientInfo()});
        rows.add(new String[]{"Duración del registro", ReportTemplate.fmtDuration(r.durationSec())});
        StringBuilder ch = new StringBuilder();
        for (EEGChannel c : r.getChannels()) ch.append(c.label()).append(" (").append(c.sampleRate()).append(" Hz)  ");
        rows.add(new String[]{"Canales utilizados", ch.toString().trim()});
        rows.add(new String[]{"Frecuencia de muestreo", r.getChannels().isEmpty() ? "-" : r.getChannels().get(0).sampleRate() + " Hz"});
        rows.add(new String[]{"Épocas analizadas", ra.numEpochs() + " épocas de " + (int) s.config.epochSec + " s"});
        rows.add(new String[]{"Anotaciones", r.getAnnotations().size() + " (etapas de sueño: " + (r.hasStageAnnotations() ? "sí" : "no") + ")"});
        b.table(new String[]{"Campo", "Valor"}, rows, new double[]{0.28, 0.72});
        b.heading2("Validación del registro");
        b.bullets(ra.validation);
    }

    public static void preprocessingSection(PDFDocumentBuilder b, AnalysisSession s) {
        RecordAnalysis ra = s.analysis; AnalysisConfiguration c = s.config; ArtifactReport ar = ra.artifacts;
        b.heading1(ReportTemplate.SECTIONS[1]);
        b.heading2("Filtros y parámetros");
        b.bullets(List.of(
                "Eliminación de tendencia lineal por mínimos cuadrados: " + (c.detrend ? "sí" : "no") + ".",
                String.format(Locale.ROOT, "Pasa-altos Butterworth 2º orden: %.2f Hz; pasa-bajos Butterworth 2º orden: %.1f Hz; filtrado de fase cero (adelante-atrás) con relleno por reflexión impar.", c.highPassHz, c.lowPassHz),
                c.notchHz > 0 ? "Filtro notch en " + c.notchHz + " Hz." : "Sin filtro notch.",
                "Las señales originales no se modifican: cada transformación genera un canal nuevo asociado al registro."));
        b.heading2("Segmentación temporal");
        b.paragraph("Épocas consecutivas sin solape de " + (int) c.epochSec + " s (" + (int) (c.epochSec * ra.processed.get(0).sampleRate()) + " muestras), compatibles con la clasificación convencional de etapas del sueño. La época final incompleta se descarta.");
        b.heading2("Detección de artefactos (canal " + ra.channelLabels.get(0) + ")");
        List<String[]> rows = new ArrayList<>();
        for (int d = 0; d < ar.detectorNames().size(); d++)
            rows.add(new String[]{ar.detectorNames().get(d), String.valueOf(ar.flaggedBy(d)), String.format(Locale.ROOT, "%.2f %%", 100.0 * ar.flaggedBy(d) / Math.max(1, ar.numEpochs()))});
        b.table(new String[]{"Detector", "Épocas marcadas", "Porcentaje"}, rows, new double[]{0.4, 0.3, 0.3});
        List<String[]> q = new ArrayList<>();
        for (ArtifactReport.Quality k : ArtifactReport.Quality.values())
            q.add(new String[]{k.text(), String.valueOf(ar.count(k)), String.format(Locale.ROOT, "%.2f %%", 100 * ar.fraction(k))});
        b.table(new String[]{"Calidad de la época", "Épocas", "Porcentaje"}, q, new double[]{0.4, 0.3, 0.3});
        b.paragraph(String.format(Locale.ROOT, "Umbrales: |x| máx. %.0f uV; z robusto de log-varianza > %.1f; curtosis en exceso > %.1f; fracción de muestras con |z robusto| > %.1f superior a %.2f %%. "
                + "Ninguna época se elimina automáticamente: solo se marcan para que el usuario decida. Porcentaje de épocas marcadas (posible artefacto o insuficiente): %.2f %%.",
                c.artMaxAbsUv, c.artVarZ, c.artKurt, c.artMadZ, 100 * c.artMadFraction, 100 * (1 - ar.fraction(ArtifactReport.Quality.ACCEPTABLE))));
    }

    public static void numericalSection(PDFDocumentBuilder b, AnalysisSession s) {
        EpochMethodResults m = s.methods; AnalysisConfiguration c = s.config;
        b.heading1(ReportTemplate.SECTIONS[2]);
        b.paragraph("Todos los métodos se aplican a la misma época (" + s.demoEpoch + ", canal " + m.channel + ", " + m.data.length + " muestras a " + (int) m.fs + " Hz).");
        b.image(ReportChartGenerator.eeg(s), 495);

        // EMD
        EMDResult e = m.emd;
        b.heading2("Descomposición empírica de modos (EMD)");
        b.code("x(t) = sum_{i=1..n} IMF_i(t) + r_n(t)\nE_r = ||x - x_hat||_2 / ||x||_2\nsifting: h_k = h_{k-1} - m_k,  m_k = (env_sup + env_inf)/2,  SD = sum (h_{k-1}-h_k)^2 / sum h_{k-1}^2");
        b.paragraph("Las envolventes se construyen interpolando máximos y mínimos con splines cúbicos naturales (sistema tridiagonal resuelto con el algoritmo de Thomas) y extensión por espejo en los bordes. Cada IMF se extrae por sifting hasta que SD < tolerancia.");
        b.table(new String[]{"Parámetro / resultado", "Valor"}, List.of(
                new String[]{"Tolerancia SD / máx. iteraciones / máx. IMF", c.emdTolerance + " / " + c.emdMaxIterations + " / " + c.emdMaxImf},
                new String[]{"IMF obtenidas", String.valueOf(e.numImfs())},
                new String[]{"Iteraciones de sifting (total)", String.valueOf(m.emdMetrics.getIterations())},
                new String[]{"Convergencia", m.emdMetrics.isConverged() ? "todas las IMF cumplieron el criterio" : "alguna IMF alcanzó el máximo de iteraciones"},
                new String[]{"Error de reconstrucción E_r", String.format(Locale.ROOT, "%.3e", e.reconstructionError())},
                new String[]{"Índice de ortogonalidad (Huang)", String.format(Locale.ROOT, "%.4f", e.orthogonalityIndex())},
                new String[]{"Tiempo / memoria asignada", String.format(Locale.ROOT, "%.2f ms / %.0f KB", m.emdMetrics.getExecutionTimeMs(), m.emdMetrics.getMemoryUsedBytes() / 1024.0)}), new double[]{0.5, 0.5});
        b.image(ReportChartGenerator.imf(s), 495);
        double[] fr = e.dominantFrequencies(), en = e.energyFractions(); List<String[]> rows = new ArrayList<>();
        for (int k = 0; k < e.numImfs(); k++) rows.add(new String[]{"IMF " + (k + 1), String.format(Locale.ROOT, "%.2f Hz", fr[k]), String.format(Locale.ROOT, "%.2f %%", 100 * en[k]), String.valueOf(e.getSiftIterations()[k]), e.getConverged()[k] ? "sí" : "no"});
        rows.add(new String[]{"Residuo", "-", String.format(Locale.ROOT, "%.2f %%", 100 * en[e.numImfs()]), "-", "-"});
        b.table(new String[]{"Componente", "Frec. dominante", "Energía", "Iter. sifting", "Convergió"}, rows, null);

        // SSA
        b.heading2("Análisis de espectro singular (SSA)");
        b.code("X (L x K) Hankel, X[i][j] = x[i+j],  K = N - L + 1\nX = sum_i sigma_i U_i V_i^T   (SVD: autovalores de X X^T = sigma^2)\nx_hat = promedio diagonal (hankelización) de las matrices agrupadas");
        b.paragraph("La matriz de trayectoria, la SVD (método de Jacobi cíclico propio), el agrupamiento por energía acumulada y la hankelización se implementan en el proyecto sin librerías de álgebra lineal.");
        var ssa = m.ssa; int k99 = ssa.componentsForEnergy(0.99);
        b.table(new String[]{"Parámetro / resultado", "Valor"}, List.of(
                new String[]{"Ventana L / componentes calculadas", c.ssaWindow + " / " + ssa.computedComponents()},
                new String[]{"Valores singulares (primeros 6)", fmt(ssa.getSingularValues(), 6)},
                new String[]{"Componentes para 99 % de energía", String.valueOf(k99)},
                new String[]{"Error de reconstrucción (grupo señal)", String.format(Locale.ROOT, "%.3e", m.ssaMetrics.getReconstructionError())},
                new String[]{"Barridos de Jacobi (convergencia)", m.ssaMetrics.getIterations() + (m.ssaMetrics.isConverged() ? " (convergió)" : " (no convergió)")},
                new String[]{"Tiempo / memoria asignada", String.format(Locale.ROOT, "%.2f ms / %.0f KB", m.ssaMetrics.getExecutionTimeMs(), m.ssaMetrics.getMemoryUsedBytes() / 1024.0)}), new double[]{0.5, 0.5});
        b.image(ReportChartGenerator.ssa(s), 495);

        // Multitaper
        b.heading2("Estimación espectral multitaper (DPSS)");
        b.code("S(f) = (1/K) sum_{k=1..K} |FFT(x[n] v_k[n])|^2 / fs   (unilateral, uV^2/Hz)\nv_k: autovectores de la matriz tridiagonal de Slepian, sum v_k^2 = 1");
        b.paragraph("Los tapers se calculan con bisección de Sturm e iteración inversa tridiagonal (coste O(N) por taper). La PSD se expresa en unidades de potencia por hercio y es comparable con el periodograma convencional.");
        double minC = Arrays.stream(m.multitaper.concentrations()).min().orElse(0);
        b.table(new String[]{"Parámetro / resultado", "Valor"}, List.of(
                new String[]{"NW / K / nfft", c.mtNW + " / " + c.mtK + " / " + m.multitaper.nfft()},
                new String[]{"Resolución en frecuencia (fs/nfft)", String.format(Locale.ROOT, "%.4f Hz", m.fs / m.multitaper.nfft())},
                new String[]{"Semiancho de banda W = NW/(N dt)", String.format(Locale.ROOT, "%.3f Hz", c.mtNW * m.fs / m.data.length)},
                new String[]{"Concentración espectral mínima (lambda_K)", String.format(Locale.ROOT, "%.5f", minC)},
                new String[]{"Tiempo multitaper / periodograma", String.format(Locale.ROOT, "%.2f ms / %.2f ms", m.mtMetrics.getExecutionTimeMs(), m.perMetrics.getExecutionTimeMs())}), new double[]{0.5, 0.5});
        b.image(ReportChartGenerator.spectra(s), 495);

        // Simpson
        b.heading2("Integración numérica de bandas (Simpson)");
        b.code("P(f1,f2) = Int_{f1}^{f2} PSD(f) df\nI ~ h/3 [ f0 + fn + 4 sum_{i impar} f_i + 2 sum_{i par, 0<i<n} f_i ],  n par");
        b.paragraph("La PSD se remuestrea con un spline cúbico en una rejilla uniforme cuyos extremos coinciden exactamente con los límites de banda; el número de subintervalos es par (si fuese impar se emplea Simpson 3/8 en el último tramo). Se compara con la regla del trapecio.");
        List<String[]> br = new ArrayList<>();
        for (FrequencyBand fb : FrequencyBand.values()) {
            double sp = m.bandSimpson.get(fb), tr = m.bandTrapezoid.get(fb);
            br.add(new String[]{fb.label() + String.format(Locale.ROOT, " (%.1f-%.0f Hz)", fb.lo(), fb.hi()), String.format(Locale.ROOT, "%.4e", sp), String.format(Locale.ROOT, "%.4e", tr),
                    String.format(Locale.ROOT, "%.2e", Math.abs(sp - tr) / Math.max(1e-30, sp)), String.format(Locale.ROOT, "%.1f %%", 100 * m.bandRelative.get(fb))});
        }
        b.table(new String[]{"Banda", "Simpson (uV^2)", "Trapecio (uV^2)", "Dif. relativa", "Potencia relativa"}, br, null);
        b.caption(String.format(Locale.ROOT, "Potencia total 0.5-30 Hz (Simpson): %.4e uV^2.", m.totalPower));
    }

    private static String fmt(double[] v, int n) { StringBuilder sb = new StringBuilder(); for (int i = 0; i < Math.min(n, v.length); i++) { if (i > 0) sb.append(", "); sb.append(String.format(Locale.ROOT, "%.2f", v[i])); } return sb.toString(); }
}
