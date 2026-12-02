package neurosignal.model;

/** Bandas clásicas del EEG de sueño. */
public enum FrequencyBand {
    DELTA("Delta", 0.5, 4), THETA("Theta", 4, 8), ALPHA("Alpha", 8, 12), SIGMA("Sigma", 12, 16), BETA("Beta", 16, 30);
    private final String label; private final double lo, hi;
    FrequencyBand(String label, double lo, double hi) { this.label = label; this.lo = lo; this.hi = hi; }
    public String label() { return label; }
    public double lo() { return lo; }
    public double hi() { return hi; }
    public static final double TOTAL_LO = 0.5, TOTAL_HI = 30.0;
}
