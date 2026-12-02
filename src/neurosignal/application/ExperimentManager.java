package neurosignal.application;

import neurosignal.model.ExperimentResult;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Guarda y recupera experimentos (parámetros + métricas) para reproducibilidad. */
public class ExperimentManager {
    private final Path dir;
    public ExperimentManager(Path dir) { this.dir = dir; }

    public Path save(ExperimentResult r, AnalysisConfiguration cfg) throws IOException {
        Files.createDirectories(dir);
        String stamp = r.getTimestamp().replaceAll("[^0-9]", "");
        Path base = dir.resolve(stamp + "_" + r.getName().replaceAll("[^A-Za-z0-9_-]", "_"));
        r.save(new File(base + ".experiment.properties"));
        cfg.save(new File(base + ".config.properties"));
        return base;
    }
    public List<Path> list() throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (var s = Files.list(dir)) { return s.filter(p -> p.toString().endsWith(".experiment.properties")).sorted().toList(); }
    }
    public ExperimentResult load(Path experimentFile) throws IOException { return ExperimentResult.load(experimentFile.toFile()); }
    /** Recupera la configuración del experimento para reproducirlo exactamente. */
    public AnalysisConfiguration loadConfig(Path experimentFile) throws IOException {
        return AnalysisConfiguration.load(new File(experimentFile.toString().replace(".experiment.properties", ".config.properties")));
    }
}
