package neurosignal.preprocessing;

import neurosignal.model.EEGChannel;

/** Cadena de preprocesamiento configurable. Nunca modifica el canal original. */
public class SignalPreprocessor {
    private final double highPassHz, lowPassHz, notchHz;
    private final boolean detrend;

    public SignalPreprocessor(boolean detrend, double highPassHz, double lowPassHz, double notchHz) {
        this.detrend = detrend; this.highPassHz = highPassHz; this.lowPassHz = lowPassHz; this.notchHz = notchHz;
    }

    public EEGChannel process(EEGChannel ch) {
        double[] x = ch.samples();
        double fs = ch.sampleRate();
        if (detrend) x = Detrending.removeLinear(x);
        x = FilterProcessor.bandpass(x, fs, highPassHz, lowPassHz);
        if (notchHz > 0 && notchHz < fs / 2) x = FilterProcessor.filtfilt(x, FilterProcessor.notch(notchHz, fs, 30));
        return ch.derive(" [filt]", x);
    }
    public String describe() {
        return String.format("detrend=%s, pasa-altos=%.2f Hz, pasa-bajos=%.1f Hz, notch=%s", detrend, highPassHz, lowPassHz, notchHz > 0 ? notchHz + " Hz" : "off");
    }
}
