package neurosignal.model;

/** Etapas del sueño (AASM). N3 agrupa las etapas 3 y 4 de Rechtschaffen-Kales. */
public enum SleepStage {
    W("W"), N1("N1"), N2("N2"), N3("N3"), REM("REM"), UNKNOWN("?");
    public static final int NUM_CLASSES = 5;
    private final String label;
    SleepStage(String label) { this.label = label; }
    public String label() { return label; }
    public int index() { return this == UNKNOWN ? -1 : ordinal(); }
    public static SleepStage fromIndex(int i) { return (i < 0 || i > 4) ? UNKNOWN : values()[i]; }
    public static SleepStage fromAnnotation(String text) {
        if (text == null) return UNKNOWN;
        String t = text.trim().toUpperCase();
        if (!t.startsWith("SLEEP STAGE")) return UNKNOWN;
        return switch (t.substring("SLEEP STAGE".length()).trim()) {
            case "W" -> W; case "1" -> N1; case "2" -> N2; case "3", "4" -> N3; case "R" -> REM; default -> UNKNOWN;
        };
    }
    public static String[] classNames() { return new String[]{"W", "N1", "N2", "N3", "REM"}; }
}
