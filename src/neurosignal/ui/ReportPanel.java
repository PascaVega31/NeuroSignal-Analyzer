package neurosignal.ui;

import neurosignal.application.*;
import neurosignal.reporting.*;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;
import java.util.List;

public class ReportPanel extends JPanel {
    private final AppContext ctx; private final JSpinner epoch = new JSpinner(new SpinnerNumberModel(0, 0, 0, 1)); private final JTextArea log = UiUtil.text();

    public ReportPanel(AppContext ctx) {
        this.ctx = ctx; setLayout(new BorderLayout()); JPanel p = UiUtil.page("Informes");
        JTextArea intro = UiUtil.text(); intro.setRows(5); intro.setText("El informe técnico PDF documenta el registro, el preprocesamiento, cada método numérico (fundamento, parámetros, convergencia, resultados), la comparación de métodos, la clasificación, el rendimiento computacional y las conclusiones. "
                + "Si aún no se han ejecutado la clasificación o los benchmarks, se ejecutan automáticamente antes de generar el informe.");
        p.add(new JPanel(new BorderLayout()) {{ add(intro, BorderLayout.NORTH); add(UiUtil.row(new JLabel("Época de demostración:"), epoch, UiUtil.button("Generar informe PDF…", ReportPanel.this::pdf), UiUtil.button("Exportar CSV…", ReportPanel.this::csv), UiUtil.button("Guardar experimento", ReportPanel.this::experiment)), BorderLayout.SOUTH); }}, BorderLayout.NORTH);
        p.add(new JScrollPane(log), BorderLayout.CENTER); add(p);
        ctx.addListener(() -> { RecordAnalysis ra = ctx.analysis(); if (ra != null) ((SpinnerNumberModel) epoch.getModel()).setMaximum(Math.max(0, ra.numEpochs() - 1)); });
    }

    private AnalysisSession prepare(java.util.function.BiConsumer<Double, String> pr) {
        var c = ctx.ctl;
        for (int i = 0; i < c.getRecords().size(); i++) if (c.getAnalyses().get(i) == null) c.analyze(i, (f, m) -> pr.accept(0.3 * f, m));
        RecordAnalysis ra = ctx.analysis(); int e = (Integer) epoch.getValue();
        if (c.getClassification() == null && ra.hasLabels()) { pr.accept(0.35, "Clasificación…"); c.runClassification(); }
        if (c.getPerformance() == null) c.runBenchmarks(ra, e, 0, (f, m) -> pr.accept(0.4 + 0.5 * f, m));
        if (c.getComparisons().isEmpty()) { pr.accept(0.92, "Comparaciones…"); c.runComparisons(ra, e, 0); }
        pr.accept(0.97, "Construyendo informe…");
        return c.buildSession(ctx.current, e, 0);
    }

    private void pdf() {
        if (!ctx.requireAnalysis()) return;
        JFileChooser fc = new JFileChooser(new File("results/reports")); fc.setSelectedFile(new File("results/reports/" + ctx.analysis().record.getId() + "_informe.pdf"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return; Path out = fc.getSelectedFile().toPath();
        ctx.background("Generando informe…", pr -> new PDFExporter().export(prepare(pr), out), p -> { log.append("PDF generado: " + p.toAbsolutePath() + "\n"); try { if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(p.toFile()); } catch (Exception ignored) { } });
    }
    private void csv() {
        if (!ctx.requireAnalysis()) return;
        JFileChooser fc = new JFileChooser(new File("data/exports")); fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return; Path dir = fc.getSelectedFile().toPath();
        ctx.background("Exportando CSV…", pr -> CSVExporter.exportAll(prepare(pr), dir), l -> { for (Path p : l) log.append("CSV: " + p + "\n"); });
    }
    private void experiment() {
        if (!ctx.requireAnalysis()) return;
        try { log.append("Experimento guardado: " + ctx.ctl.saveExperiment("informe", ctx.analysis()) + ".*\n"); } catch (Exception e) { ctx.error(e); }
    }
}
