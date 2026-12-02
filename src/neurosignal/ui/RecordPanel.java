package neurosignal.ui;

import neurosignal.model.EEGRecord;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;

public class RecordPanel extends JPanel {
    private final AppContext ctx; private final DefaultListModel<String> model = new DefaultListModel<>(); private final JList<String> list = new JList<>(model);
    private final JTextArea validation = UiUtil.text(); private boolean refreshing;
    private final JSpinner subjects = new JSpinner(new SpinnerNumberModel(4, 1, 40, 1)), epochs = new JSpinner(new SpinnerNumberModel(240, 40, 1200, 20));

    public RecordPanel(AppContext ctx) {
        this.ctx = ctx; setLayout(new BorderLayout()); JPanel p = UiUtil.page("Registros");
        JPanel top = new JPanel(); top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(UiUtil.row(UiUtil.button("Abrir EDF (PSG + hipnograma)…", this::openEdf), UiUtil.button("Analizar todos", this::analyzeAll), UiUtil.button("Quitar todos", this::clear)));
        top.add(UiUtil.row(new JLabel("Datos sintéticos — sujetos:"), subjects, new JLabel("épocas:"), epochs, UiUtil.button("Generar", this::generate)));
        JLabel hint = new JLabel("<html><i>Sleep-EDF: seleccione el archivo «…-PSG.edf» y luego su «…-Hypnogram.edf». Se leen los canales EEG Fpz-Cz y Pz-Oz. Los datos sintéticos NO son fisiología real.</i></html>");
        top.add(hint); p.add(top, BorderLayout.NORTH);
        list.addListSelectionListener(e -> { if (!refreshing && !e.getValueIsAdjusting() && list.getSelectedIndex() >= 0 && list.getSelectedIndex() != ctx.current) { ctx.current = list.getSelectedIndex(); showValidation(); ctx.fire(); } });
        JSplitPane sp = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, new JScrollPane(list), new JScrollPane(validation)); sp.setResizeWeight(0.35);
        p.add(sp, BorderLayout.CENTER); add(p); ctx.addListener(this::refreshList);
    }

    private void refreshList() {
        int sel = ctx.current; refreshing = true; model.clear();
        for (int i = 0; i < ctx.ctl.getRecords().size(); i++) { EEGRecord r = ctx.ctl.getRecords().get(i); model.addElement(r.getId() + "   [" + (ctx.ctl.getAnalyses().get(i) != null ? "analizado" : "pendiente") + "]  " + String.format("%.0f min", r.durationSec() / 60)); }
        if (sel >= 0 && sel < model.size()) list.setSelectedIndex(sel);
        refreshing = false;
    }
    private void showValidation() {
        var ra = ctx.analysis();
        if (ra != null) { validation.setText(String.join("\n", ra.validation)); return; }
        if (ctx.current < ctx.ctl.getRecords().size()) validation.setText(neurosignal.reader.RecordValidator.validate(ctx.ctl.getRecords().get(ctx.current), ctx.ctl.getConfig().epochSec).stream().reduce("", (a, b) -> a + b + "\n"));
    }

    private void openEdf() {
        JFileChooser fc = new JFileChooser(new File("data/raw/sleep-edf")); fc.setDialogTitle("Seleccione el archivo PSG (.edf)");
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path psg = fc.getSelectedFile().toPath(); Path hyp = null;
        if (JOptionPane.showConfirmDialog(this, "¿Desea seleccionar el archivo de hipnograma (anotaciones EDF+)?", "Hipnograma", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            fc.setDialogTitle("Seleccione el hipnograma (.edf)"); fc.setSelectedFile(null);
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) hyp = fc.getSelectedFile().toPath();
        }
        final Path h = hyp;
        ctx.background("Leyendo EDF…", pr -> ctx.ctl.loadEdf(psg, h), r -> { ctx.current = ctx.ctl.getRecords().size() - 1; ctx.fire(); showValidation(); });
    }
    private void generate() {
        int n = (Integer) subjects.getValue(), e = (Integer) epochs.getValue();
        ctx.background("Generando registros sintéticos…", pr -> ctx.ctl.generateSynthetic(n, e, System.nanoTime() % 100000), r -> { ctx.current = ctx.ctl.getRecords().size() - n; ctx.fire(); });
    }
    private void analyzeAll() {
        if (!ctx.hasRecords()) return;
        ctx.background("Analizando…", pr -> { ctx.ctl.analyzeAll(pr); return null; }, r -> { ctx.fire(); showValidation(); });
    }
    private void clear() { ctx.ctl.clear(); ctx.current = 0; model.clear(); validation.setText(""); ctx.fire(); }
}
