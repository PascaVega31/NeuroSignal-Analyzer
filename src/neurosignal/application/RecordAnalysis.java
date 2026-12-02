package neurosignal.application;

import neurosignal.analysis.SleepPatternAnalyzer;
import neurosignal.artifacts.ArtifactReport;
import neurosignal.model.*;

import java.util.*;

/** Resultado del procesamiento de un registro (original intacto + derivados). */
public class RecordAnalysis {
    public EEGRecord record;
    public AnalysisConfiguration config;
    public List<String> channelLabels = new ArrayList<>();
    public List<EEGChannel> processed = new ArrayList<>();
    public List<List<EEGSegment>> segments = new ArrayList<>();   // [canal][época]
    public ArtifactReport artifacts;
    public double[][] features;                                    // [época][característica]
    public String[] featureNames;
    public double[][][] relBandPower;                              // [época][canal][banda]
    public int[] labels;                                           // etapa de referencia (-1 = desconocida)
    public SleepStage[] stages;
    public int[] predictedHMM, predictedBaseline;
    public SleepPatternAnalyzer.SleepStats sleepStats;
    public List<String> validation = new ArrayList<>();
    public int numEpochs() { return features == null ? 0 : features.length; }
    public boolean hasLabels() { if (labels == null) return false; for (int l : labels) if (l >= 0) return true; return false; }
}
