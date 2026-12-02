package neurosignal.numerical.emd;

import neurosignal.numerical.common.*;
import neurosignal.util.Stats;

import java.util.ArrayList;
import java.util.List;

/** Descomposición empírica de modos. Entrada: señal 1-D. */
public class EMD extends AbstractNumericalMethod<double[], EMDResult> {
    private final ConvergenceCriteria criteria;
    private final double fs;

    public EMD(ConvergenceCriteria criteria, double fs) { this.criteria = criteria; this.fs = fs; }
    public EMD(double fs) { this(ConvergenceCriteria.defaults(), fs); }
    public ConvergenceCriteria getCriteria() { return criteria; }
    @Override public String getMethodName() { return "EMD"; }

    @Override protected EMDResult compute(double[] x) {
        double[] residue = x.clone();
        List<double[]> imfs = new ArrayList<>();
        List<Integer> its = new ArrayList<>();
        List<Boolean> conv = new ArrayList<>();
        double e0 = Stats.energy(x);
        boolean allConv = true; int totalIt = 0;
        while (imfs.size() < criteria.maxComponents()) {
            int ext = EnvelopeInterpolator.maxima(residue).length + EnvelopeInterpolator.minima(residue).length;
            if (ext < 3 || Stats.energy(residue) < 1e-12 * e0) break;      // residuo monótono
            SiftingProcess.SiftResult r = SiftingProcess.extract(residue, criteria);
            imfs.add(r.imf()); its.add(r.iterations()); conv.add(r.converged());
            allConv &= r.converged(); totalIt += r.iterations();
            for (int i = 0; i < residue.length; i++) residue[i] -= r.imf()[i];
        }
        boolean[] cv = new boolean[conv.size()];
        for (int i = 0; i < cv.length; i++) cv[i] = conv.get(i);
        EMDResult res = new EMDResult(x.clone(), imfs.toArray(new double[0][]), residue,
                its.stream().mapToInt(Integer::intValue).toArray(), cv, fs);
        metrics.setIterations(totalIt);
        metrics.setConverged(allConv);
        metrics.setReconstructionError(res.reconstructionError());
        metrics.putExtra("n_imf", imfs.size());
        return res;
    }
}
