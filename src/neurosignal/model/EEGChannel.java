package neurosignal.model;

/** Canal EEG continuo. Inmutable por convención: cada transformación crea un canal nuevo. */
public record EEGChannel(String label, double sampleRate, String unit, double[] samples) {
    public double durationSec() { return samples.length / sampleRate; }
    public int length() { return samples.length; }
    public EEGChannel derive(String suffix, double[] newSamples) { return new EEGChannel(label + suffix, sampleRate, unit, newSamples); }
}
