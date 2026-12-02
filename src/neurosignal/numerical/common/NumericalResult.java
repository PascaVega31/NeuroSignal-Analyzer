package neurosignal.numerical.common;

import java.util.Map;

/** Resultado de un método numérico con resumen escalar. */
public interface NumericalResult {
    String getMethodName();
    Map<String, Double> summary();
}
