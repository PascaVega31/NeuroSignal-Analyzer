package neurosignal.reporting;

import neurosignal.application.*;
import neurosignal.classification.ClassificationEvaluator.Outcome;
import neurosignal.model.FrequencyBand;
import neurosignal.numerical.comparison.ComparisonResult;
import neurosignal.performance.BenchmarkResult;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Exporta los resultados numéricos a CSV para que no queden limitados al PDF. */
public final class CSVExporter {
    private CSVExporter() {}

    public static List<Path> exportAll(AnalysisSession s, Path dir) throws IOException {
        Files.createDirectories(dir);
        List<Path> out = new ArrayList<>(); RecordAnalysis ra = s.analysis; String id = ra.record.getId();
        Path f = dir.resolve(id + "_features.csv");
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(f))) {
            w.print("epoch,start_sec,stage,quality"); for (String n : ra.featureNames) w.print("," + n); w.println();
            for (int e = 0; e < ra.numEpochs(); e++) {
                w.print(e + "," + e * s.config.epochSec + "," + ra.stages[e].label() + "," + ra.artifacts.quality(e));
                for (double v : ra.features[e]) w.print("," + v); w.println();
            }
        }
        out.add(f);
        f = dir.resolve(id + "_band_power_relative.csv");
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(f))) {
            w.print("epoch"); for (String c : ra.channelLabels) for (FrequencyBand b : FrequencyBand.values()) w.print("," + c.replace(',', '_') + ":" + b.label()); w.println();
            for (int e = 0; e < ra.numEpochs(); e++) { w.print(e); for (double[] cb : ra.relBandPower[e]) for (double v : cb) w.print("," + v); w.println(); }
        }
        out.add(f);
        if (ra.predictedHMM != null) {
            f = dir.resolve(id + "_predictions.csv");
            try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(f))) {
                w.println("epoch,reference,baseline,hmm_viterbi");
                for (int e = 0; e < ra.numEpochs(); e++) w.println(e + "," + ra.stages[e].label() + "," + neurosignal.model.SleepStage.fromIndex(ra.predictedBaseline[e]).label() + "," + neurosignal.model.SleepStage.fromIndex(ra.predictedHMM[e]).label());
            }
            out.add(f);
        }
        f = dir.resolve(id + "_comparisons.csv");
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(f))) {
            for (ComparisonResult c : s.comparisons) { w.println("# " + c.getTitle()); w.println(q(c.getColumns().toArray(new String[0]))); for (String[] r : c.getRows()) w.println(q(r)); w.println(); }
        }
        out.add(f);
        if (s.classification != null) {
            f = dir.resolve(id + "_classification_metrics.csv");
            try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(f))) {
                w.println("classifier,accuracy,macro_precision,macro_recall,macro_f1,weighted_f1,kappa");
                for (Outcome o : s.classification) w.println(q(new String[]{o.name()}) + "," + o.metrics().accuracy + "," + o.metrics().macroPrecision + "," + o.metrics().macroRecall + "," + o.metrics().macroF1 + "," + o.metrics().weightedF1 + "," + o.metrics().kappa);
            }
            out.add(f);
        }
        if (s.performance != null) {
            f = dir.resolve(id + "_benchmarks.csv");
            try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(f))) {
                w.println("method,warmup,runs,median_ms,mean_ms,std_ms,min_ms,max_ms,p95_ms,median_alloc_bytes,quality_value,quality_label");
                for (BenchmarkResult r : s.performance.getBenchmarks()) w.println(q(new String[]{r.name()}) + "," + r.warmup() + "," + r.runs() + "," + r.medianMs() + "," + r.meanMs() + "," + r.stdMs() + "," + r.minMs() + "," + r.maxMs() + "," + r.p95Ms() + "," + r.medianAllocBytes() + "," + r.qualityValue() + "," + q(new String[]{r.qualityLabel()}));
            }
            out.add(f);
        }
        f = dir.resolve(id + "_config.properties"); s.config.save(f.toFile()); out.add(f);
        return out;
    }
    private static String q(String[] cells) { StringBuilder sb = new StringBuilder(); for (int i = 0; i < cells.length; i++) { if (i > 0) sb.append(','); sb.append('"').append(cells[i].replace("\"", "\"\"")).append('"'); } return sb.toString(); }
}
