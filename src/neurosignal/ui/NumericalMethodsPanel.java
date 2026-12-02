package neurosignal.ui;

import neurosignal.application.*;
import neurosignal.model.FrequencyBand;
import neurosignal.numerical.common.NumericalMetrics;
import neurosignal.visualization.*;

import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

public class NumericalMethodsPanel extends JPanel {
    private final AppContext ctx; private final JSpinner epoch = new JSpinner(new SpinnerNumberModel(0, 0, 0, 1)); private final JComboBox<String> channel = new JComboBox<>();
    private final IMFViewer imf = new IMFViewer(); private final SSAViewer ssa = new SSAViewer(); private final SpectrumViewer spec = new SpectrumViewer();
    private final JTextArea emdText = UiUtil.text(), ssaText = UiUtil.text(), mtText = UiUtil.text(); private final JPanel integ = new JPanel(new BorderLayout());
    private EpochMethodResults last; private boolean updating;

    public NumericalMethodsPanel(AppContext ctx) {
        this.ctx = ctx; setLayout(new BorderLayout()); JPanel p = UiUtil.page("Métodos numéricos");
        p.add(UiUtil.row(new JLabel("Canal:"), channel, new JLabel("Época:"), epoch, UiUtil.button("Ejecutar EMD · SSA · Multitaper · Simpson", this::run)), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("EMD", split(imf, emdText)); tabs.addTab("SSA", split(ssa, ssaText)); tabs.addTab("Multitaper", split(spec, mtText)); tabs.addTab("Integración (Simpson)", integ);
        p.add(tabs, BorderLayout.CENTER); add(p); ctx.addListener(this::refresh); refresh();
    }
    private static JSplitPane split(Component a, Component b) { JSplitPane s = new JSplitPane(JSplitPane.VERTICAL_SPLIT, a, new JScrollPane(b)); s.setResizeWeight(0.75); return s; }

    private void refresh() {
        RecordAnalysis ra = ctx.analysis(); updating = true; channel.removeAllItems();
        if (ra != null) {
            for (String c : ra.channelLabels) channel.addItem(c);
            SpinnerNumberModel m = (SpinnerNumberModel) epoch.getModel(); m.setMaximum(Math.max(0, ra.numEpochs() - 1)); if ((Integer) m.getNumber() > ra.numEpochs() - 1) m.setValue(0);
        }
        updating = false;
    }

    private void run() {
        if (!ctx.requireAnalysis()) return;
        RecordAnalysis ra = ctx.analysis(); int e = (Integer) epoch.getValue(), ch = Math.max(0, channel.getSelectedIndex());
        ctx.background("Ejecutando métodos numéricos…", pr -> ctx.ctl.runMethods(ra, e, ch), r -> { last = r; show(r); });
    }

    private static String metrics(NumericalMetrics m) {
        return String.format(Locale.ROOT, "Tiempo: %.2f ms | Memoria asignada: %.0f KB | Iteraciones: %d | Convergió: %s", m.getExecutionTimeMs(), m.getMemoryUsedBytes() / 1024.0, m.getIterations(), m.isConverged() ? "sí" : "no");
    }

    private void show(EpochMethodResults r) {
        imf.setResult(r.emd, r.fs); ssa.setResult(r.ssa, r.fs);
        StringBuilder s = new StringBuilder("Época " + r.epoch + " — " + r.channel + "\n" + metrics(r.emdMetrics) + "\n");
        s.append(String.format(Locale.ROOT, "IMF: %d | Error de reconstrucción E_r = %.3e | Índice de ortogonalidad = %.4f%n", r.emd.numImfs(), r.emd.reconstructionError(), r.emd.orthogonalityIndex()));
        double[] f = r.emd.dominantFrequencies(), en = r.emd.energyFractions();
        for (int k = 0; k < r.emd.numImfs(); k++) s.append(String.format(Locale.ROOT, "  IMF %d: %.2f Hz, energía %.1f %%, sifting %d it. (%s)%n", k + 1, f[k], 100 * en[k], r.emd.getSiftIterations()[k], r.emd.getConverged()[k] ? "convergió" : "máx. iter."));
        emdText.setText(s.toString()); emdText.setCaretPosition(0);
        StringBuilder t = new StringBuilder(metrics(r.ssaMetrics) + "\n");
        t.append(String.format(Locale.ROOT, "Ventana L=%d | componentes calculadas: %d | para 99%% energía: %d | error (grupo señal): %.3e%n", r.ssa.getWindowLength(), r.ssa.computedComponents(), r.ssa.componentsForEnergy(0.99), r.ssaMetrics.getReconstructionError()));
        t.append("Valores singulares (primeros 8): "); for (int k = 0; k < Math.min(8, r.ssa.getSingularValues().length); k++) t.append(String.format(Locale.ROOT, "%.1f ", r.ssa.getSingularValues()[k]));
        t.append("\nFrecuencias dominantes de las 8 primeras componentes (Hz): "); for (int k = 0; k < Math.min(8, r.ssa.computedComponents()); k++) t.append(String.format(Locale.ROOT, "%.1f ", r.ssa.getDominantFrequencies()[k]));
        ssaText.setText(t.toString());
        spec.setSpectra(List.of("Periodograma (Hann)", "Multitaper"), List.of(r.periodogram.freqs(), r.multitaper.freqs()), List.of(r.periodogram.psd(), r.multitaper.psd()));
        mtText.setText(String.format(Locale.ROOT, "Multitaper: NW=%.1f, K=%d, nfft=%d, resolución %.4f Hz | tiempo %.2f ms (periodograma %.2f ms)%nConcentración espectral min = %.5f | PSD en uV²/Hz (unilateral)",
                r.multitaper.nw(), r.multitaper.k(), r.multitaper.nfft(), r.fs / r.multitaper.nfft(), r.mtMetrics.getExecutionTimeMs(), r.perMetrics.getExecutionTimeMs(), Arrays.stream(r.multitaper.concentrations()).min().orElse(0)));
        List<String[]> rows = new ArrayList<>();
        for (FrequencyBand b : FrequencyBand.values())
            rows.add(new String[]{b.label(), String.format(Locale.ROOT, "%.1f–%.0f", b.lo(), b.hi()), String.format(Locale.ROOT, "%.4e", r.bandSimpson.get(b)), String.format(Locale.ROOT, "%.4e", r.bandTrapezoid.get(b)),
                    String.format(Locale.ROOT, "%.2e", Math.abs(r.bandSimpson.get(b) - r.bandTrapezoid.get(b)) / Math.max(1e-30, r.bandSimpson.get(b))), String.format(Locale.ROOT, "%.1f %%", 100 * r.bandRelative.get(b))});
        rows.add(new String[]{"Total", "0.5–30", String.format(Locale.ROOT, "%.4e", r.totalPower), "", "", "100 %"});
        integ.removeAll(); integ.add(UiUtil.table(new String[]{"Banda", "Hz", "Simpson (uV²)", "Trapecio (uV²)", "Dif. relativa", "Relativa"}, rows)); integ.revalidate(); integ.repaint();
    }
}
