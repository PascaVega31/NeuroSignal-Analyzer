package neurosignal.numerical.integration;

import neurosignal.numerical.common.AbstractNumericalMethod;

import java.util.function.DoubleUnaryOperator;

/** Regla del trapecio compuesta: T = h [ (f0+fn)/2 + sum f_i ]. */
public class TrapezoidIntegrator extends AbstractNumericalMethod<IntegrationInput, IntegrationResult> implements NumericalIntegrator {
    @Override public String getMethodName() { return "Trapecio"; }

    @Override public double rule(double[] y, double h) {
        int n = y.length - 1;
        if (n < 1) return 0;
        double s = 0.5 * (y[0] + y[n]);
        for (int i = 1; i < n; i++) s += y[i];
        return s * h;
    }

    @Override protected IntegrationResult compute(IntegrationInput in) {
        double[] y = in.y(); double h = in.h();
        double t = rule(y, h), err = Double.NaN;
        if (y.length >= 5 && (y.length - 1) % 2 == 0) {            // Richardson: |T_h - T_2h| / 3
            double[] y2 = new double[(y.length - 1) / 2 + 1];
            for (int i = 0; i < y2.length; i++) y2[i] = y[2 * i];
            err = Math.abs(t - rule(y2, 2 * h)) / 3.0;
        }
        return new IntegrationResult(getMethodName(), t, y.length - 1, h, err);
    }

    @Override public IntegrationResult integrate(DoubleUnaryOperator f, double a, double b, int n) {
        double h = (b - a) / n; double[] y = new double[n + 1];
        for (int i = 0; i <= n; i++) y[i] = f.applyAsDouble(a + i * h);
        return execute(new IntegrationInput(y, h));
    }
}
