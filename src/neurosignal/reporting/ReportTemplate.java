package neurosignal.reporting;

/** Plantilla conceptual del informe: títulos, pies y convenciones de formato. */
public final class ReportTemplate {
    public static final String APP = "NeuroSignal Analyzer";
    public static final String FOOTER = "NeuroSignal Analyzer · Reporte experimental";
    public static final String[] SECTIONS = {"01. Información del registro", "02. Preprocesamiento", "03. Métodos numéricos", "04. Comparación de métodos",
            "05. Clasificación", "06. Rendimiento computacional", "07. Conclusiones"};
    public static final String DISCLAIMER = "Los resultados son matemáticos y experimentales: una descomposición en IMF o en componentes SSA no representa automáticamente actividad neuronal "
            + "de una región cerebral, y la clasificación automática de etapas de sueño no constituye un diagnóstico clínico.";
    private ReportTemplate() {}
    public static String fmtDuration(double sec) { int s = (int) Math.round(sec); return String.format("%d:%02d:%02d (%.1f min)", s / 3600, (s / 60) % 60, s % 60, sec / 60); }
}
