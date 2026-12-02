package neurosignal.application;

import neurosignal.model.FrequencyBand;
import neurosignal.numerical.common.NumericalMetrics;
import neurosignal.numerical.emd.EMDResult;
import neurosignal.numerical.integration.IntegrationResult;
import neurosignal.numerical.multitaper.MultitaperResult;
import neurosignal.numerical.ssa.SSAResult;

import java.util.Map;

/** Salida de aplicar todos los métodos numéricos a una época concreta. */
public class EpochMethodResults {
    public int epoch; public String channel; public double fs; public double[] data;
    public EMDResult emd; public NumericalMetrics emdMetrics;
    public SSAResult ssa; public NumericalMetrics ssaMetrics;
    public MultitaperResult multitaper, periodogram; public NumericalMetrics mtMetrics, perMetrics;
    public Map<FrequencyBand, Double> bandSimpson, bandTrapezoid, bandRelative;
    public double totalPower;
}
