package neurosignal.reporting;

import neurosignal.application.AnalysisSession;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Punto de entrada del informe técnico PDF; delega cada sección en clases especializadas. */
public class PDFExporter {
    public Path export(AnalysisSession s, Path out) throws IOException {
        PDFDocumentBuilder b = new PDFDocumentBuilder("NeuroSignal Analyzer - Informe de análisis EEG", ReportTemplate.FOOTER);
        b.title("NeuroSignal Analyzer", "Informe técnico de procesamiento numérico de EEG · " + s.analysis.record.getId() + " · "
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        b.paragraph("Este documento registra qué se hizo, cómo se hizo, qué resultados se obtuvieron y qué tan eficiente fue computacionalmente. Todos los valores han sido calculados por el programa a partir del registro indicado.");
        MethodAnalysisReport.recordSection(b, s);
        MethodAnalysisReport.preprocessingSection(b, s);
        MethodAnalysisReport.numericalSection(b, s);
        ComparisonReport.write(b, s);
        ClassificationReport.write(b, s);
        PerformanceReportBuilder.write(b, s);
        ConclusionsReport.write(b, s);
        if (out.getParent() != null) Files.createDirectories(out.getParent());
        Files.write(out, b.build());
        return out;
    }
}
