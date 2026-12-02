package neurosignal.visualization;

import neurosignal.model.FrequencyBand;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** PSD en dB (10 log10 uV^2/Hz) con bandas frecuenciales sombreadas. */
public class SpectrumViewer extends LinePlotViewer {
    private boolean showBands = true;
    private double maxFreq = 30;
    public SpectrumViewer() { xLabel = "Frecuencia (Hz)"; yLabel = "PSD (dB re 1 uV²/Hz)"; title = "Densidad espectral de potencia"; }
    public void setShowBands(boolean b) { showBands = b; repaint(); }
    public void setMaxFreq(double f) { maxFreq = f; repaint(); }

    /** Añade series (frecuencias, PSD lineal). */
    public void setSpectra(List<String> names, List<double[]> freqs, List<double[]> psds) {
        List<Series> out = new ArrayList<>();
        for (int s = 0; s < names.size(); s++) {
            List<Double> x = new ArrayList<>(), y = new ArrayList<>();
            for (int i = 0; i < freqs.get(s).length; i++) if (freqs.get(s)[i] <= maxFreq) { x.add(freqs.get(s)[i]); y.add(10 * Math.log10(psds.get(s)[i] + 1e-20)); }
            out.add(new Series(names.get(s), x.stream().mapToDouble(Double::doubleValue).toArray(), y.stream().mapToDouble(Double::doubleValue).toArray(), null, false));
        }
        xRange = new double[]{0, maxFreq}; series.clear(); series.addAll(out); repaint();
    }

    @Override protected void drawContent(Graphics2D g, int w, int h) {
        drawTitle(g, w);
        Axes a = buildAxes(w, h);
        if (showBands) {
            Color[] bc = {new Color(0x1F6FB2), new Color(0x2E9E5B), new Color(0xC9A227), new Color(0xD9541E), new Color(0x8E44AD)};
            g.setFont(Axes.FONT_SM);
            for (FrequencyBand b : FrequencyBand.values()) {
                if (b.lo() > a.x1) continue;
                double x1 = a.X(Math.max(b.lo(), a.x0)), x2 = a.X(Math.min(b.hi(), a.x1));
                Color c = bc[b.ordinal()];
                g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 28));
                g.fillRect((int) x1, a.py, (int) (x2 - x1), a.ph);
                g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 200));
                g.drawString(b.label(), (int) x1 + 3, a.py + a.ph - 5);
            }
        }
        a.drawFrame(g, xLabel, yLabel, true, true, true);
        drawSeries(g, a);
        String[] n = new String[series.size()]; Color[] c = new Color[series.size()];
        for (int i = 0; i < n.length; i++) { n[i] = series.get(i).name(); c[i] = PALETTE[i % PALETTE.length]; }
        legend(g, a.px + a.pw - 6, a.py + 16, n, c);
    }
}
