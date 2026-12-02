package neurosignal.ui;

import neurosignal.application.RecordAnalysis;
import neurosignal.classification.ClassificationEvaluator.Outcome;
import neurosignal.model.SleepStage;
import neurosignal.visualization.*;

import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

public class ClassificationPanel extends JPanel {
    private final AppContext ctx; private final ConfusionMatrixViewer cm1 = new ConfusionMatrixViewer(), cm2 = new ConfusionMatrixViewer();
    private final HypnogramViewer hyp = new HypnogramViewer(); private final JPanel metrics = new JPanel(new BorderLayout()); private final JLabel note = new JLabel(" ");

    public ClassificationPanel(AppContext ctx) {
        this.ctx = ctx; setLayout(new BorderLayout()); JPanel p = UiUtil.page("Clasificación (HMM + Viterbi)");
        JPanel top = new JPanel(new BorderLayout()); top.add(UiUtil.row(UiUtil.button("Ejecutar validación cruzada por sujetos", this::run)), BorderLayout.NORTH); top.add(note, BorderLayout.SOUTH);
        p.add(top, BorderLayout.NORTH);
        JPanel cms = new JPanel(new GridLayout(1, 2, 8, 8)); cms.add(cm1); cms.add(cm2);
        JSplitPane lower = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, metrics, hyp); lower.setResizeWeight(0.5);
        JSplitPane sp = new JSplitPane(JSplitPane.VERTICAL_SPLIT, cms, lower); sp.setResizeWeight(0.6);
        p.add(sp, BorderLayout.CENTER); add(p); ctx.addListener(() -> { if (ctx.ctl.getClassification() != null) show(ctx.ctl.getClassification()); });
    }

    private void run() {
        if (!ctx.requireAnalysis()) return;
        ctx.background("Entrenando y evaluando (validación cruzada)…", pr -> ctx.ctl.runClassification(), r -> ctx.fire());
    }

    private void show(List<Outcome> res) {
        Outcome a = res.get(0), b = res.get(1);
        cm1.setMatrix("Matriz de confusión — " + a.name(), a.confusion()); cm2.setMatrix("Matriz de confusión — " + b.name(), b.confusion());
        note.setText(a.subjectWise() ? "Validación cruzada por sujetos (" + ctx.ctl.getConfig().cvFolds + " pliegues): sin fuga de datos." : "AVISO: un solo sujeto → bloques temporales (NO es validación por sujetos; métricas optimistas). Genere varios sujetos.");
        List<String[]> rows = new ArrayList<>();
        for (Outcome o : res) rows.add(new String[]{o.name(), pct(o.metrics().accuracy), pct(o.metrics().macroPrecision), pct(o.metrics().macroRecall), pct(o.metrics().macroF1), String.format(Locale.ROOT, "%.3f", o.metrics().kappa)});
        String[] names = SleepStage.classNames();
        for (int k = 0; k < 5; k++) rows.add(new String[]{"  F1 " + names[k] + " (base / HMM)", pct(a.metrics().f1[k]), pct(b.metrics().f1[k]), "", "", ""});
        metrics.removeAll(); metrics.add(UiUtil.table(new String[]{"Clasificador", "Accuracy", "Precision", "Recall", "F1 macro", "Kappa"}, rows)); metrics.revalidate(); metrics.repaint();
        RecordAnalysis ra = ctx.analysis();
        if (ra != null) hyp.setData(ra.labels, ra.predictedHMM, ra.config.epochSec);
    }
    private static String pct(double v) { return String.format(Locale.ROOT, "%.1f %%", 100 * v); }
}
