package zw.ac.msu.gmbdss.evaluation;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Small helper for reading named metric values from Stage 4-7 CSV reports.
 */
public final class MetricTable {
    private final Map<String, Double> values = new LinkedHashMap<>();

    public static MetricTable readBaseline(Path path) throws IOException {
        requireFile(path);
        MetricTable table = new MetricTable();
        try (CSVParser parser = parse(path)) {
            for (CSVRecord row : parser) {
                String key = row.get("model") + "|" + row.get("split") + "|" + row.get("metric");
                table.values.put(key, Double.parseDouble(row.get("value")));
            }
        }
        return table;
    }

    public static MetricTable readRegression(Path path) throws IOException {
        requireFile(path);
        MetricTable table = new MetricTable();
        try (CSVParser parser = parse(path)) {
            for (CSVRecord row : parser) {
                String period = row.get("period");
                table.values.put(period + "|MAE", Double.parseDouble(row.get("mae")));
                table.values.put(period + "|RMSE", Double.parseDouble(row.get("rmse")));
                table.values.put(period + "|R_SQUARED", Double.parseDouble(row.get("r_squared")));
                table.values.put(period + "|MAPE_PERCENT", Double.parseDouble(row.get("mape_percent")));
            }
        }
        return table;
    }

    public static MetricTable readHotspot(Path path) throws IOException {
        requireFile(path);
        MetricTable table = new MetricTable();
        try (CSVParser parser = parse(path)) {
            for (CSVRecord row : parser) {
                String period = row.get("period");
                for (String metric : new String[]{
                        "accuracy", "precision", "recall", "f1", "balanced_accuracy", "roc_auc"}) {
                    String text = row.get(metric);
                    table.values.put(period + "|" + metric.toUpperCase(),
                            "NaN".equalsIgnoreCase(text) ? Double.NaN : Double.parseDouble(text));
                }
            }
        }
        return table;
    }

    public double get(String key) {
        Double value = values.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Required metric was not found: " + key);
        }
        return value;
    }

    private static CSVParser parse(Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();
        return CSVParser.parse(path, StandardCharsets.UTF_8, format);
    }

    private static void requireFile(Path path) {
        if (!Files.isRegularFile(path)) {
            throw new IllegalArgumentException("Required report was not found: " + path);
        }
    }
}
