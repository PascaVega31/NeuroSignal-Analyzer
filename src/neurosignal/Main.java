package neurosignal;

import neurosignal.application.CliRunner;

import java.util.*;

/** Punto de entrada. Sin argumentos abre la interfaz gráfica; con --cli ejecuta el análisis completo sin ventanas. */
public class Main {
    public static void main(String[] args) throws Exception {
        Map<String, String> opt = new LinkedHashMap<>();
        boolean cli = false;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--cli")) cli = true;
            else if (args[i].startsWith("--") && i + 1 < args.length) opt.put(args[i].substring(2), args[++i]);
        }
        if (cli) System.exit(CliRunner.run(opt));
        javax.swing.SwingUtilities.invokeLater(() -> new neurosignal.ui.MainWindow().setVisible(true));
    }
}
