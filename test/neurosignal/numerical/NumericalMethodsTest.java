package neurosignal.numerical;

import neurosignal.numerical.emd.*;
import neurosignal.numerical.integration.*;
import neurosignal.numerical.multitaper.EigenvalueSolver;
import neurosignal.numerical.ssa.*;
import neurosignal.testing.T;
import neurosignal.util.Stats;

import java.util.Random;

public class NumericalMethodsTest {
    public static double[] tones(int n, double fs, double[] f, double[] a, double noise, long seed) {
        Random r = new Random(seed); double[] x = new double[n];
        for (int i = 0; i < n; i++) { double v = noise * r.nextGaussian(); for (int k = 0; k < f.length; k++) v += a[k] * Math.sin(2 * Math.PI * f[k] * i / fs); x[i] = v; }
        return x;
    }
    public static double[] tone(int n, double fs, double f, double a) { return tones(n, fs, new double[]{f}, new double[]{a}, 0, 0); }

    // ---- splines cúbicos ----
    public static void testSplinePassesThroughNodes() {
        double[] x = {0, 1, 2.5, 3, 4.2, 6}, y = {1, -2, 0.5, 3, 2, -1}; CubicSpline s = new CubicSpline(x, y);
        for (int i = 0; i < x.length; i++) T.near(y[i], s.eval(x[i]), 1e-12, "nodo " + i);
    }
    public static void testSplineReproducesLinearExactly() {
        double[] x = new double[10], y = new double[10]; for (int i = 0; i < 10; i++) { x[i] = i * 0.7; y[i] = 3 * x[i] - 2; }
        CubicSpline s = new CubicSpline(x, y); for (double t = 0; t < 6.3; t += 0.37) T.near(3 * t - 2, s.eval(t), 1e-10, "recta en " + t);
    }
    public static void testSplineApproximatesSine() {
        int n = 21; double[] x = new double[n], y = new double[n]; for (int i = 0; i < n; i++) { x[i] = i * 2 * Math.PI / (n - 1); y[i] = Math.sin(x[i]); }
        CubicSpline s = new CubicSpline(x, y); double maxErr = 0;
        for (double t = 1; t < 5.2; t += 0.01) maxErr = Math.max(maxErr, Math.abs(s.eval(t) - Math.sin(t)));
        T.less(maxErr, 2e-3, "error interior del spline sobre sin(x)");
        double[] tt = {1.0, 2.0, 3.0, 4.0}; double[] v = s.evalAll(tt); for (int i = 0; i < tt.length; i++) T.near(s.eval(tt[i]), v[i], 1e-12, "evalAll == eval");
    }
    public static void testSplineConvergenceOrder() {
        T.greater(splErr(11) / splErr(21), 6, "el error del spline debe decrecer ~16x al duplicar nodos (orden 4)");
    }
    static double splErr(int n) {
        double[] x = new double[n], y = new double[n]; for (int i = 0; i < n; i++) { x[i] = i * 2 * Math.PI / (n - 1); y[i] = Math.sin(x[i]); }
        CubicSpline s = new CubicSpline(x, y); double m = 0; for (double t = 1.5; t < 4.5; t += 0.01) m = Math.max(m, Math.abs(s.eval(t) - Math.sin(t))); return m;
    }

    // ---- EMD ----
    public static void testEmdReconstructsExactly() {
        double[] x = tones(2000, 100, new double[]{3, 12}, new double[]{1, 0.6}, 0.1, 1);
        EMDResult r = new EMD(100).execute(x);
        T.less(r.reconstructionError(), 1e-12, "E_r de reconstrucción EMD");
        T.greater(r.numImfs(), 1, "número de IMF");
    }
    public static void testEmdRecoversKnownOscillations() {
        int n = 3000; double fs = 100; double[] hi = tone(n, fs, 12, 0.6), lo = tone(n, fs, 3, 1.0);
        double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = hi[i] + lo[i];
        EMDResult r = new EMD(fs).execute(x);
        T.greater(Math.abs(Stats.correlation(r.getImfs()[0], hi)), 0.97, "IMF1 vs componente de 12 Hz");
        double best = 0; for (double[] imf : r.getImfs()) best = Math.max(best, Math.abs(Stats.correlation(imf, lo))); T.greater(best, 0.97, "alguna IMF vs componente de 3 Hz");
        T.near(12, r.dominantFrequencies()[0], 0.5, "frecuencia dominante de IMF1");
    }
    /** Sensibilidad al ruido: EMD recupera el tono con ruido bajo y se degrada con ruido alto (mezcla de modos); SSA se mantiene robusto. */
    static double[] noisyRecovery(double sd) {
        int n = 3000; double fs = 100; double[] hi = tone(n, fs, 12, 0.6), lo = tone(n, fs, 3, 1.0); Random rnd = new Random(2);
        double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = hi[i] + lo[i] + sd * rnd.nextGaussian();
        EMDResult r = new EMD(fs).execute(x); double best = 0; for (double[] imf : r.getImfs()) best = Math.max(best, Math.abs(Stats.correlation(imf, hi)));
        T.less(r.reconstructionError(), 1e-12, "la reconstrucción EMD sigue siendo exacta con ruido");
        SSAResult s = new SSA(100, 20, 0.99, fs).execute(x); java.util.List<Integer> ib = new java.util.ArrayList<>();
        for (int k = 0; k < 8; k++) if (Math.abs(s.getDominantFrequencies()[k] - 12) < 0.6) ib.add(k);
        return new double[]{best, ib.isEmpty() ? 0 : Stats.correlation(s.reconstruct(ib.stream().mapToInt(Integer::intValue).toArray()), hi)};
    }
    public static void testEmdAndSsaSensitivityToNoise() {
        double[] low = noisyRecovery(0.05), mid = noisyRecovery(0.10), high = noisyRecovery(0.30);
        T.greater(low[0], 0.98, "EMD con ruido bajo"); T.greater(mid[0], 0.85, "EMD con ruido moderado"); T.isTrue(high[0] < low[0] - 0.1, "EMD se degrada con ruido alto (mezcla de modos)");
        T.greater(high[1], 0.99, "SSA conserva el tono de 12 Hz incluso con ruido alto");
    }
    public static void testImfValidatorOnSinusoid() {
        double[] s = tone(2000, 100, 5, 1); IMFValidator.Validation v = IMFValidator.validate(s);
        T.isTrue(v.countCondition(), "una sinusoide cumple la condición #extremos ~ #cruces"); T.less(v.meanEnvelopeRatio(), 0.1, "media de envolventes ~ 0");
    }
    public static void testEmdMetricsFilled() {
        EMD e = new EMD(100); e.execute(tones(1500, 100, new double[]{2, 9}, new double[]{1, 1}, 0.05, 3));
        T.greater(e.getMetrics().getExecutionTimeMs(), 0, "tiempo medido"); T.greater(e.getMetrics().getIterations(), 0, "iteraciones"); T.isTrue(e.getMetrics().isConverged(), "convergencia");
    }

    // ---- SSA ----
    public static void testSsaSinusoidHasTwoDominantSingularValues() {
        double[] x = tone(1000, 100, 5, 2); SSA ssa = new SSA(60, 20, 0.99, 100); SSAResult r = ssa.execute(x); double[] s = r.getSingularValues();
        T.near(s[0], s[1], 0.02 * s[0], "par de valores singulares iguales"); T.less(s[2] / s[0], 1e-6, "resto ~ 0");
        T.less(r.reconstructionError(new int[]{0, 1}), 1e-8, "reconstrucción de rango 2");
        T.near(5, r.getDominantFrequencies()[0], 0.3, "frecuencia del vector propio");
    }
    public static void testSsaRecoversKnownComponents() {
        double fs = 100; int n = 2000; double[] a = tone(n, fs, 2, 1), b = tone(n, fs, 10, 0.5); Random r = new Random(4);
        double[] x = new double[n]; for (int i = 0; i < n; i++) x[i] = a[i] + b[i] + 0.05 * r.nextGaussian();
        SSAResult res = new SSA(100, 20, 0.99, fs).execute(x);
        java.util.List<Integer> ia = new java.util.ArrayList<>(), ib = new java.util.ArrayList<>();
        for (int k = 0; k < 8; k++) { double f = res.getDominantFrequencies()[k]; if (Math.abs(f - 2) < 0.6) ia.add(k); else if (Math.abs(f - 10) < 0.6) ib.add(k); }
        T.greater(Stats.correlation(res.reconstruct(ia.stream().mapToInt(Integer::intValue).toArray()), a), 0.99, "componente de 2 Hz");
        T.greater(Stats.correlation(res.reconstruct(ib.stream().mapToInt(Integer::intValue).toArray()), b), 0.99, "componente de 10 Hz");
    }
    public static void testSvdReconstructsTrajectoryMatrix() {
        double[] x = tones(80, 10, new double[]{1, 2.3}, new double[]{1, 0.5}, 0.2, 5); int L = 20; TrajectoryMatrix tm = new TrajectoryMatrix(x, L);
        SingularValueDecomposition svd = SingularValueDecomposition.of(tm); int K = tm.cols(); double maxErr = 0, fro = 0, sum2 = 0;
        for (int i = 0; i < L; i++) for (int j = 0; j < K; j++) fro += tm.at(i, j) * tm.at(i, j);
        for (double s : svd.singularValues()) sum2 += s * s; T.near(fro, sum2, 1e-8 * fro, "||X||_F^2 = sum sigma^2");
        double[][] Xr = new double[L][K];
        for (int k = 0; k < svd.rank(); k++) { double[] u = svd.leftVector(k), v = svd.rightVector(k); for (int i = 0; i < L; i++) for (int j = 0; j < K; j++) Xr[i][j] += svd.singularValues()[k] * u[i] * v[j]; }
        for (int i = 0; i < L; i++) for (int j = 0; j < K; j++) maxErr = Math.max(maxErr, Math.abs(Xr[i][j] - tm.at(i, j)));
        T.less(maxErr, 1e-8, "U Sigma V^T reproduce X");
        for (int k = 1; k < svd.rank(); k++) T.isTrue(svd.singularValues()[k - 1] >= svd.singularValues()[k] - 1e-12, "valores singulares ordenados");
    }
    public static void testSvdVectorsOrthonormal() {
        TrajectoryMatrix tm = new TrajectoryMatrix(tones(100, 10, new double[]{1}, new double[]{1}, 0.3, 6), 25); SingularValueDecomposition s = SingularValueDecomposition.of(tm);
        for (int i = 0; i < 6; i++) for (int j = 0; j < 6; j++) T.near(i == j ? 1 : 0, Stats.dot(s.leftVector(i), s.leftVector(j)), 1e-9, "<U" + i + ",U" + j + ">");
    }
    public static void testHankelizationOfHankelMatrixIsIdentity() {
        double[] x = tones(50, 10, new double[]{1}, new double[]{1}, 0.1, 7); int L = 12, K = 50 - L + 1; double[][] M = new double[L][K];
        for (int i = 0; i < L; i++) for (int j = 0; j < K; j++) M[i][j] = x[i + j];
        double[] g = Hankelization.diagonalAverage(M); for (int i = 0; i < 50; i++) T.near(x[i], g[i], 1e-12, "g[" + i + "]");
    }
    public static void testHankelizationRankOneMatchesDense() {
        double[] u = {1, 2, 3}, w = {4, 5, 6, 7}; double[][] M = new double[3][4]; for (int i = 0; i < 3; i++) for (int j = 0; j < 4; j++) M[i][j] = u[i] * w[j];
        double[] a = Hankelization.diagonalAverage(M), b = Hankelization.diagonalAverageRankOne(u, w); for (int i = 0; i < a.length; i++) T.near(a[i], b[i], 1e-12, "rank-1 " + i);
    }

    // ---- Integración ----
    public static void testSimpsonExactForCubics() {
        T.near(4.0, new SimpsonIntegrator().integrate(x -> x * x * x, 0, 2, 4).value(), 1e-12, "Simpson exacta para x^3");
        T.near(1.0 / 3.0, new SimpsonIntegrator().integrate(x -> x * x, 0, 1, 2).value(), 1e-14, "Simpson exacta para x^2");
    }
    public static void testSimpsonFourthOrderConvergence() {
        SimpsonIntegrator s = new SimpsonIntegrator(); double e10 = Math.abs(s.integrate(Math::sin, 0, Math.PI, 10).value() - 2), e20 = Math.abs(s.integrate(Math::sin, 0, Math.PI, 20).value() - 2);
        T.near(16, e10 / e20, 1.5, "razón de errores (orden 4)"); T.less(e10, 2e-4, "error con n=10");
    }
    public static void testSimpsonOddIntervalsUseThreeEighths() {
        SimpsonIntegrator s = new SimpsonIntegrator(); T.less(Math.abs(s.integrate(Math::sin, 0, Math.PI, 11).value() - 2), 2e-4, "n impar (Simpson 3/8 final)");
        T.near(1.0, s.integrate(x -> x, 0, Math.sqrt(2), 3).value(), 1e-12, "n=3 exacto"); T.near(0.5, s.integrate(x -> x, 0, 1, 1).value(), 1e-12, "n=1 trapecio");
    }
    public static void testTrapezoidSecondOrderAndWorseThanSimpson() {
        TrapezoidIntegrator t = new TrapezoidIntegrator(); double e10 = Math.abs(t.integrate(Math::sin, 0, Math.PI, 10).value() - 2), e20 = Math.abs(t.integrate(Math::sin, 0, Math.PI, 20).value() - 2);
        T.near(4, e10 / e20, 0.4, "razón de errores (orden 2)"); T.greater(e10, Math.abs(new SimpsonIntegrator().integrate(Math::sin, 0, Math.PI, 10).value() - 2) * 10, "trapecio peor que Simpson");
    }
    public static void testSimpsonErrorEstimateIsReasonable() {
        IntegrationResult r = new SimpsonIntegrator().integrate(Math::exp, 0, 1, 8); double real = Math.abs(r.value() - (Math.E - 1));
        T.greater(r.errorEstimate(), real * 0.3, "estimación de Richardson ~ error real"); T.less(r.errorEstimate(), real * 40 + 1e-12, "estimación no absurda");
    }

    // ---- Eigen (tridiagonal) ----
    public static void testTridiagonalEigenvaluesAndVectors() {
        int n = 60; double[] d = new double[n], e = new double[n - 1]; java.util.Arrays.fill(d, 2); java.util.Arrays.fill(e, -1);
        double[] lam = EigenvalueSolver.largestEigenvalues(d, e, 3);
        for (int j = 0; j < 3; j++) T.near(2 - 2 * Math.cos((n - j) * Math.PI / (n + 1)), lam[j], 1e-9, "autovalor " + j);
        double[] v = EigenvalueSolver.eigenvector(d, e, lam[0], 1); double res = 0;
        for (int i = 0; i < n; i++) { double tv = d[i] * v[i] + (i > 0 ? e[i - 1] * v[i - 1] : 0) + (i < n - 1 ? e[i] * v[i + 1] : 0); res = Math.max(res, Math.abs(tv - lam[0] * v[i])); }
        T.less(res, 1e-7, "residuo ||Tv - lambda v||");
    }
}
