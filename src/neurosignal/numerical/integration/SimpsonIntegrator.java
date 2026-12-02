package neurosignal.numerical.integration;

import neurosignal.numerical.common.AbstractNumericalMethod;

import java.util.function.DoubleUnaryOperator;

/**
 * Simpson compuesta: I ~ h/3 [ f0 + fn + 4 sum_{i impar} f_i + 2 sum_{i par, 0<i<n} f_i ], n par.
 * Si n es impar, los tres últimos subintervalos usan Simpson 3/8; si n = 1, trapecio.
 */
public class SimpsonIntegrator extends AbstractNumericalMethod<IntegrationInput, IntegrationResult> implements NumericalIntegrator {
    @Override public String getMethodName() { return "Simpson"; }

    @Override public double rule(double[] y, double h) {
        int n = y.length - 1;
        if (n < 1) return 0;
        if (n == 1) return 0.5 * h * (y[0] + y[1]);
        int nEven = (n % 2 == 0) ? n : n - 3;       // tramo cubierto por Simpson 1/3
        double total = 0;
        if (nEven >= 2) {
            double odd = 0, even = 0;
            for (int i = 1; i < nEven; i++) { if (i % 2 == 1) odd += y[i]; else even += y[i]; }
            total = h / 3.0 * (y[0] + y[nEven] + 4 * odd + 2 * even);
        }
        if (n % 2 == 1) {                            // Simpson 3/8 en [n-3, n]
            if (n >= 3) total += 3 * h / 8.0 * (y[n - 3] + 3 * y[n - 2] + 3 * y[n - 1] + y[n]);
        }
        return total;
    }

    @Override protected IntegrationResult compute(IntegrationInput in) {
        double[] y = in.y(); double h = in.h();
        double s = rule(y, h), err = Double.NaN;
        if (y.length >= 5 && (y.length - 1) % 2 == 0) {           // Richardson: |S_h - S_2h| / 15
            double[] y2 = new double[(y.length - 1) / 2 + 1];
            for (int i = 0; i < y2.length; i++) y2[i] = y[2 * i];
            if (y2.length >= 3) err = Math.abs(s - rule(y2, 2 * h)) / 15.0;
        }
        return new IntegrationResult(getMethodName(), s, y.length - 1, h, err);
    }

    @Override public IntegrationResult integrate(DoubleUnaryOperator f, double a, double b, int n) {
        double h = (b - a) / n; double[] y = new double[n + 1];
        for (int i = 0; i <= n; i++) y[i] = f.applyAsDouble(a + i * h);
        return execute(new IntegrationInput(y, h));
    }
}
