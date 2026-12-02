package neurosignal.reporting;

import neurosignal.application.AnalysisSession;
import neurosignal.numerical.comparison.ComparisonResult;
import neurosignal.visualization.ComparisonViewer;

import java.util.*;

/** Sección 04: tablas comparativas, errores, diferencias espectrales, tiempo y memoria, ventajas y limitaciones. */
public final class ComparisonReport {
    private ComparisonReport() {}

    public static void write(PDFDocumentBuilder b, AnalysisSession s) {
        b.heading1(ReportTemplate.SECTIONS[3]);
        b.paragraph("Cada experimento se ejecuta sobre los mismos datos y bajo parámetros controlados. No se concluye que un método sea mejor por haber sido más rápido en una sola ejecución: el análisis es multicriterio (calidad, tiempo, memoria y estabilidad); las mediciones repetidas están en la sección 06.");
        for (ComparisonResult c : s.comparisons) {
            b.heading2(c.getTitle());
            b.table(c.getColumns().toArray(new String[0]), c.getRows(), null);
            for (String n : c.getNotes()) b.caption(n);
        }
        // gráfico de barras: error de reconstrucción y tiempos de EMD/SSA
        ComparisonResult d = s.comparisons.get(0);
        ComparisonViewer v = new ComparisonViewer();
        v.setData("EMD vs. SSA: tiempo (ms) y memoria (KB)", "valor", new String[]{"Tiempo (ms)", "Memoria (KB)"}, new String[]{"EMD", "SSA"},
                new double[][]{{d.value("emd_time_ms"), d.value("emd_mem_kb")}, {d.value("ssa_time_ms"), d.value("ssa_mem_kb")}}, true);
        b.image(v.renderScaled(720, 260, 2), 460);
        if (s.comparisons.size() > 1) {
            ComparisonResult sp = s.comparisons.get(1); ComparisonViewer v2 = new ComparisonViewer();
            v2.setData("Estimación espectral: rugosidad y variabilidad (menor = más estable)", "valor", new String[]{"Rugosidad", "Variabilidad (CV)"}, new String[]{"Period. rect.", "Period. Hann", "Multitaper"},
                    new double[][]{{sp.value("rough_per"), sp.value("cv_per")}, {sp.value("rough_hann"), sp.value("cv_hann")}, {sp.value("rough_mt"), sp.value("cv_mt")}}, false);
            b.image(v2.renderScaled(720, 260, 2), 460);
        }
        b.heading2("Ventajas y limitaciones");
        b.bullets(List.of(
                "EMD: adaptativo y sin base predefinida, reconstruye exactamente; sin embargo es sensible al ruido y a la mezcla de modos, no tiene garantía teórica de ortogonalidad y depende del tratamiento de bordes y de la tolerancia de sifting.",
                "SSA: base derivada de los datos con fundamento algebraico claro (SVD), permite elegir cuántas componentes conservar (reducción de dimensionalidad) y medir la reconstrucción; su coste crece con la ventana L (SVD de L x L) y requiere agrupar componentes.",
                "Multitaper: reduce la varianza del periodograma y la fuga espectral a costa de resolución (ancho 2W) y del cálculo de tapers; el periodograma es el más barato pero el más ruidoso.",
                "Simpson: orden O(h^4) y exacta hasta polinomios cúbicos; el trapecio es O(h^2). Sobre una PSD ruidosa la diferencia práctica es pequeña, pero Simpson converge más rápido al refinar la rejilla."));
    }
}
