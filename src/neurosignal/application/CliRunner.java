package neurosignal.application;

import neurosignal.model.EEGRecord;
import neurosignal.reporting.CSVExporter;
import neurosignal.reporting.PDFExporter;
import neurosignal.synthetic.SyntheticSleepGenerator;

import java.nio.file.*;
import java.util.*;

/** Ejecución sin interfaz: genera el informe PDF y los CSV de un análisis completo. */
public final class CliRunner {
    private CliRunner() {}

    public static int run(Map<String, String> opt) throws Exception {
        EEGAnalysisController ctl = new EEGAnalysisController();
        Path outDir = Path.of(opt.getOrDefault("out", "results/reports"));
        if (opt.containsKey("config")) ctl.setConfig(AnalysisConfiguration.load(Path.of(opt.get("config")).toFile()));
        if (opt.containsKey("edf")) {
            for (String f : opt.get("edf").split(";")) {
                String[] parts = f.split("\\|");
                ctl.loadEdf(Path.of(parts[0]), parts.length > 1 ? Path.of(parts[1]) : null);
            }
        } else {
            int subjects = Integer.parseInt(opt.getOrDefault("subjects", "4")), epochs = Integer.parseInt(opt.getOrDefault("epochs", "240"));
            System.out.println("[CLI] Generando " + subjects + " registros sintéticos de " + epochs + " épocas");
            ctl.generateSynthetic(subjects, epochs, Long.parseLong(opt.getOrDefault("seed", "42")));
        }
        ctl.getConfig().demoEpoch = Math.min(ctl.getConfig().demoEpoch, ctl.getRecords().get(0).numEpochs(ctl.getConfig().epochSec) - 1);
        ctl.analyzeAll((p, m) -> System.out.printf("[CLI] %5.1f%% %s%n", 100 * p, m));
        System.out.println("[CLI] Clasificación (validación cruzada por sujetos)");
        ctl.runClassification();
        for (var o : ctl.getClassification()) System.out.printf("[CLI]   %-26s acc=%.3f  F1(macro)=%.3f  kappa=%.3f%n", o.name(), o.metrics().accuracy, o.metrics().macroF1, o.metrics().kappa);
        int demo = ctl.getConfig().demoEpoch;
        System.out.println("[CLI] Comparaciones y benchmarks");
        ctl.runComparisons(ctl.getAnalyses().get(0), demo, 0);
        ctl.runBenchmarks(ctl.getAnalyses().get(0), demo, 0, (p, m) -> System.out.printf("[CLI] %5.1f%% %s%n", 100 * p, m));
        AnalysisSession session = ctl.buildSession(0, demo, 0);
        Path pdf = new PDFExporter().export(session, outDir.resolve(session.analysis.record.getId() + "_informe.pdf"));
        List<Path> csv = CSVExporter.exportAll(session, Path.of(opt.getOrDefault("csv", "data/exports")));
        Path exp = ctl.saveExperiment("cli_run", session.analysis);
        System.out.println("[CLI] PDF: " + pdf.toAbsolutePath() + " (" + Files.size(pdf) / 1024 + " KB)");
        csv.forEach(p -> System.out.println("[CLI] CSV: " + p));
        System.out.println("[CLI] Experimento guardado: " + exp);
        return 0;
    }
}
