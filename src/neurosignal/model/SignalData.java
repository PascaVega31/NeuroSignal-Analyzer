package neurosignal.model;

/** Señal 1-D con frecuencia de muestreo. */
public record SignalData(double[] x, double fs) {
    public double durationSec() { return x.length / fs; }
}
