package neurosignal.numerical.common;

/** Interfaz común de todos los métodos numéricos del sistema. */
public interface NumericalMethod<I, O> {
    String getMethodName();
    O execute(I input);
    NumericalMetrics getMetrics();
    void reset();
}
