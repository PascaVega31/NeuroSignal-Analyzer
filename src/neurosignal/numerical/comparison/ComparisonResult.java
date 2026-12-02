package neurosignal.numerical.comparison;

import java.util.*;

/** Resultado tabular de una comparación + valores numéricos para graficar. */
public class ComparisonResult {
    private final String title;
    private final List<String> columns = new ArrayList<>();
    private final List<String[]> rows = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();
    private final Map<String, Double> values = new LinkedHashMap<>();

    public ComparisonResult(String title, String... columns) { this.title = title; this.columns.addAll(Arrays.asList(columns)); }
    public ComparisonResult row(String... cells) { rows.add(cells); return this; }
    public ComparisonResult note(String n) { notes.add(n); return this; }
    public ComparisonResult value(String k, double v) { values.put(k, v); return this; }
    public String getTitle() { return title; }
    public List<String> getColumns() { return columns; }
    public List<String[]> getRows() { return rows; }
    public List<String> getNotes() { return notes; }
    public Map<String, Double> getValues() { return values; }
    public double value(String k) { return values.getOrDefault(k, Double.NaN); }
}
