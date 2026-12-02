package neurosignal.application;

import neurosignal.classification.ClassificationEvaluator;
import neurosignal.model.*;
import neurosignal.numerical.comparison.ComparisonResult;
import neurosignal.numerical.emd.EMDResult;
import neurosignal.numerical.multitaper.MultitaperResult;
import neurosignal.numerical.ssa.SSAResult;
import neurosignal.performance.PerformanceReport;

import java.util.*;

/** Todo lo necesario para generar el informe técnico. */
public class AnalysisSession {
    public AnalysisConfiguration config;
    public RecordAnalysis analysis;
    public List<RecordAnalysis> cohort = new ArrayList<>();
    public int demoEpoch; public String demoChannel; public double demoFs;
    public EpochMethodResults methods;
    public List<ComparisonResult> comparisons = new ArrayList<>();
    public List<ClassificationEvaluator.Outcome> classification;
    public PerformanceReport performance;
    public List<String> notes = new ArrayList<>();
}
