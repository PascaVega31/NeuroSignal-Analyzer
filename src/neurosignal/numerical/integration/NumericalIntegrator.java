package neurosignal.numerical.integration;

import neurosignal.numerical.common.NumericalMethod;

import java.util.function.DoubleUnaryOperator;

public interface NumericalIntegrator extends NumericalMethod<IntegrationInput, IntegrationResult> {
    /** Integra f en [a,b] con n subintervalos. */
    IntegrationResult integrate(DoubleUnaryOperator f, double a, double b, int n);
    /** Valor de la regla sobre y con paso h (sin estimación de error). */
    double rule(double[] y, double h);
}
