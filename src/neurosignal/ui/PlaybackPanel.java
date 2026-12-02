package neurosignal.ui;

import neurosignal.analysis.SpectrogramGenerator;
import neurosignal.application.RecordAnalysis;
import neurosignal.model.*;
import neurosignal.playback.*;
import neurosignal.visualization.*;

import javax.swing.*;
import java.awt.*;
import java.util.Locale;

/** EEG Viewer: reproducción temporal con cursor sincronizado entre EEG, espectrograma e hipnograma. */
public class PlaybackPanel extends JPanel {
    private final AppContext ctx; private final EEGViewer eeg = new EEGViewer(); private final SpectrogramViewer spec = new SpectrogramViewer(); private final HypnogramViewer hyp = new HypnogramViewer();
    private final JLabel info = new JLabel(" "); private final JSlider slider = new JSlider(0, 1, 0); private final JButton playBtn = new JButton("Reproducir");
    private final JComboBox<String> speed = new JComboBox<>(new String[]{"0.5×", "1×", "2×", "5×", "10×", "30×", "60×"}); private final JCheckBox raw = new JCheckBox("Señal original (sin filtrar)");
    private final SynchronizedCursor cursor = new SynchronizedCursor(); private EEGPlaybackController pc; private RecordAnalysis ra; private boolean updating;

    public PlaybackPanel(AppContext ctx) {
        this.ctx = ctx; setLayout(new BorderLayout()); JPanel p = UiUtil.page("EEG Viewer · Reproducción");
        JPanel center = new JPanel(new GridLayout(3, 1, 6, 6)); center.add(eeg); center.add(spec); center.add(hyp);
        JPanel ctl = new JPanel(new BorderLayout());
        ctl.add(UiUtil.row(playBtn, UiUtil.button("Detener", () -> { if (pc != null) pc.stop(); }), UiUtil.button("« Época", () -> { if (pc != null) pc.stepEpochs(-1); }), UiUtil.button("Época »", () -> { if (pc != null) pc.stepEpochs(1); }),
                new JLabel("Velocidad:"), speed, raw), BorderLayout.NORTH);
        ctl.add(slider, BorderLayout.CENTER); ctl.add(info, BorderLayout.SOUTH);
        p.add(center, BorderLayout.CENTER); p.add(ctl, BorderLayout.SOUTH); add(p);
        playBtn.addActionListener(e -> { if (pc == null) return; if (pc.getState() == PlaybackState.PLAYING) pc.pause(); else pc.play(); });
        speed.setSelectedIndex(1); speed.addActionListener(e -> { if (pc != null) pc.setSpeed(Double.parseDouble(((String) speed.getSelectedItem()).replace("×", ""))); });
        raw.addActionListener(e -> setChannels());
        slider.addChangeListener(e -> { if (!updating && pc != null) pc.seek(slider.getValue()); });
        cursor.addListener(eeg); cursor.addListener(spec); cursor.addListener(hyp); cursor.addListener(this::onCursor);
        ctx.addListener(this::refresh);
    }

    private void setChannels() {
        if (ra == null) return;
        java.util.List<EEGChannel> ch = raw.isSelected() ? ra.record.getChannels().stream().filter(c -> ra.channelLabels.contains(c.label())).toList() : ra.processed;
        eeg.setChannels(ch);
    }

    private void refresh() {
        RecordAnalysis a = ctx.analysis();
        if (a == ra) { if (ra != null) { hyp.setData(ra.hasLabels() ? ra.labels : null, ra.predictedHMM, ra.config.epochSec); onCursor(cursor.get()); } return; }
        if (pc != null) pc.pause();
        ra = a; if (ra == null) return;
        double dur = ra.numEpochs() * ra.config.epochSec;
        pc = new EEGPlaybackController(new TimelineController(dur, ra.config.epochSec), cursor);
        pc.addStateListener(s -> playBtn.setText(s == PlaybackState.PLAYING ? "Pausa" : "Reproducir"));
        updating = true; slider.setMaximum((int) dur); slider.setValue(0); updating = false;
        eeg.setWindow(0, ra.config.epochSec); setChannels();
        hyp.setData(ra.hasLabels() ? ra.labels : null, ra.predictedHMM, ra.config.epochSec);
        spec.setSpectrogram(null); final RecordAnalysis target = ra;
        ctx.background("Calculando espectrograma…", pr -> SpectrogramGenerator.generate(target.processed.get(0), 4, 2, 30), sg -> { if (target == ra) spec.setSpectrogram(sg); });
        cursor.set(0);
    }

    private void onCursor(double t) {
        if (ra == null) return;
        updating = true; slider.setValue((int) t); updating = false;
        int e = Math.max(0, Math.min(ra.numEpochs() - 1, (int) (t / ra.config.epochSec)));
        StringBuilder s = new StringBuilder(String.format(Locale.ROOT, "Época %d · t=%d:%02d:%02d · ", e, (int) t / 3600, ((int) t / 60) % 60, (int) t % 60));
        if (ra.hasLabels()) s.append("Referencia: ").append(ra.stages[e].label()).append(" · ");
        if (ra.predictedHMM != null) s.append("Estimado (HMM): ").append(SleepStage.fromIndex(ra.predictedHMM[e]).label()).append(" · ");
        s.append("Calidad: ").append(ra.artifacts.quality(e).text()).append(" · ");
        double[] rel = ra.relBandPower[e][0]; int i = 0;
        for (FrequencyBand b : FrequencyBand.values()) s.append(String.format(Locale.ROOT, "%s %.0f%% ", b.label().substring(0, 1), 100 * rel[i++]));
        info.setText(s.toString());
    }
}
