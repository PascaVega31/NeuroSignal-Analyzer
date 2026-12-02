package neurosignal.numerical.ssa;

import neurosignal.numerical.common.AbstractNumericalMethod;

import java.util.*;

/** Análisis de espectro singular: incrustación -> SVD -> agrupamiento -> promedio diagonal. */
public class SSA extends AbstractNumericalMethod<double[], SSAResult> {
    private final int L, maxComponents;
    private final double fs, energyFraction;

    public SSA(int windowLength, int maxComponents, double energyFraction, double fs) {
        this.L = windowLength; this.maxComponents = maxComponents; this.energyFraction = energyFraction; this.fs = fs;
    }
    @Override public String getMethodName() { return "SSA"; }
    public int getWindowLength() { return L; }

    @Override protected SSAResult compute(double[] x) {
        TrajectoryMatrix tm = new TrajectoryMatrix(x, L);
        SingularValueDecomposition svd = SingularValueDecomposition.of(tm);
        int r = Math.min(maxComponents, svd.rank());
        double[][] elem = new double[r][];
        double[] dom = new double[r];
        for (int k = 0; k < r; k++) {
            double[] u = svd.leftVector(k);
            double[] w = tm.transposeTimes(u);                       // X_k = u (X^T u)^T
            elem[k] = Hankelization.diagonalAverageRankOne(u, w);
            dom[k] = ComponentGrouping.dominantFrequency(u, fs);
        }
        List<ComponentGrouping.Group> groups0 = ComponentGrouping.byCumulativeEnergy(svd.singularValues(), energyFraction);
        List<ComponentGrouping.Group> groups = groups0;
        SSAResult res;
        // el grupo señal solo puede usar componentes realmente calculadas
        int[] sigAll = groups.get(0).indices();
        int[] sig = java.util.Arrays.stream(sigAll).filter(k -> k < r).toArray();
        groups = new ArrayList<>(groups); groups.set(0, new ComponentGrouping.Group(groups.get(0).name(), sig));
        res = new SSAResult(x.clone(), svd.singularValues(), elem, groups, L, fs, dom);
        metrics.setReconstructionError(res.reconstructionError(sig));
        metrics.setIterations(svd.jacobiSweeps());
        metrics.setConverged(svd.jacobiSweeps() < 60);
        metrics.putExtra("signal_components", sig.length);
        return res;
    }
}
