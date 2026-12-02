package neurosignal.model;

import java.io.*;
import java.time.LocalDateTime;
import java.util.*;

/** Resultado de un experimento: parámetros + métricas, persistible para reproducirlo. */
public class ExperimentResult {
    private final String name, timestamp;
    private final Map<String, String> parameters = new LinkedHashMap<>();
    private final Map<String, Double> metrics = new LinkedHashMap<>();
    private final List<String> notes = new ArrayList<>();
    public ExperimentResult(String name) { this(name, LocalDateTime.now().toString()); }
    public ExperimentResult(String name, String timestamp) { this.name = name; this.timestamp = timestamp; }
    public String getName() { return name; }
    public String getTimestamp() { return timestamp; }
    public Map<String, String> getParameters() { return parameters; }
    public Map<String, Double> getMetrics() { return metrics; }
    public List<String> getNotes() { return notes; }
    public ExperimentResult param(String k, Object v) { parameters.put(k, String.valueOf(v)); return this; }
    public ExperimentResult metric(String k, double v) { metrics.put(k, v); return this; }

    public Properties toProperties() {
        Properties p = new Properties();
        p.setProperty("experiment.name", name); p.setProperty("experiment.timestamp", timestamp);
        parameters.forEach((k, v) -> p.setProperty("param." + k, v));
        metrics.forEach((k, v) -> p.setProperty("metric." + k, Double.toString(v)));
        for (int i = 0; i < notes.size(); i++) p.setProperty("note." + i, notes.get(i));
        return p;
    }
    public static ExperimentResult fromProperties(Properties p) {
        ExperimentResult r = new ExperimentResult(p.getProperty("experiment.name", "?"), p.getProperty("experiment.timestamp", ""));
        for (String k : new TreeSet<>(p.stringPropertyNames())) {
            if (k.startsWith("param.")) r.parameters.put(k.substring(6), p.getProperty(k));
            else if (k.startsWith("metric.")) r.metrics.put(k.substring(7), Double.parseDouble(p.getProperty(k)));
            else if (k.startsWith("note.")) r.notes.add(p.getProperty(k));
        }
        return r;
    }
    public void save(File f) throws IOException {
        try (Writer w = new OutputStreamWriter(new FileOutputStream(f), "UTF-8")) { toProperties().store(w, "NeuroSignal Analyzer experiment"); }
    }
    public static ExperimentResult load(File f) throws IOException {
        Properties p = new Properties();
        try (Reader r = new InputStreamReader(new FileInputStream(f), "UTF-8")) { p.load(r); }
        return fromProperties(p);
    }
}
