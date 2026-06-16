package zw.ac.msu.gmbdss.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import zw.ac.msu.gmbdss.config.ProjectPaths;
import zw.ac.msu.gmbdss.features.FeatureCatalog;
import zw.ac.msu.gmbdss.features.ModelFeaturePlan;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Selects genuine 2025 test examples for the Stage 9 console demonstration.
 */
public final class Stage9DemoDataLoader {
    public Stage9DemoData load() throws IOException {
        List<Map<String, String>> mainRows = readRows(ProjectPaths.mainDataset());
        Map<String, String> demandTarget = mainRows.stream()
                .filter(row -> "2025".equals(row.get("year")))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No 2025 demand example was found."));

        String depotId = demandTarget.get("depot_id");
        String productId = demandTarget.get("product_id");
        LocalDate targetDate = LocalDate.parse(demandTarget.get("record_date"));
        List<DemandHistoryPoint> history = mainRows.stream()
                .filter(row -> depotId.equals(row.get("depot_id")))
                .filter(row -> productId.equals(row.get("product_id")))
                .filter(row -> LocalDate.parse(row.get("record_date")).isBefore(targetDate))
                .sorted(Comparator.comparing(row -> LocalDate.parse(row.get("record_date"))))
                .skip(Math.max(0, countEarlier(mainRows, depotId, productId, targetDate) - 12))
                .map(this::toDemandPoint)
                .toList();

        List<Map<String, String>> storageRows = readRows(ProjectPaths.storageDataset());
        Map<String, String> hotspotTarget = storageRows.stream()
                .filter(row -> "2025".equals(row.get("year")))
                .filter(row -> "1".equals(row.get("storage_hotspot_label")))
                .findFirst()
                .orElseGet(() -> storageRows.stream()
                        .filter(row -> "2025".equals(row.get("year")))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("No 2025 hotspot example was found.")));

        return new Stage9DemoData(
                new DemandForecastRequest(depotId, productId, history),
                number(demandTarget, "quantity_demanded_units"),
                selectedValues(FeatureCatalog.storageHotspot(), hotspotTarget),
                Integer.parseInt(hotspotTarget.get("storage_hotspot_label")),
                selectedValues(FeatureCatalog.distributionEfficiency(), demandTarget),
                number(demandTarget, "distribution_efficiency_pct"));
    }

    private long countEarlier(
            List<Map<String, String>> rows,
            String depotId,
            String productId,
            LocalDate targetDate) {
        return rows.stream()
                .filter(row -> depotId.equals(row.get("depot_id")))
                .filter(row -> productId.equals(row.get("product_id")))
                .filter(row -> LocalDate.parse(row.get("record_date")).isBefore(targetDate))
                .count();
    }

    private DemandHistoryPoint toDemandPoint(Map<String, String> row) {
        return new DemandHistoryPoint(
                LocalDate.parse(row.get("record_date")),
                number(row, "quantity_demanded_units"),
                number(row, "unit_selling_price_usd"),
                number(row, "rainfall_mm"),
                number(row, "average_temperature_c"),
                number(row, "opening_stock_units"));
    }

    private Map<String, String> selectedValues(
            ModelFeaturePlan plan,
            Map<String, String> row) {
        Map<String, String> selected = new LinkedHashMap<>();
        for (String feature : plan.selectedFeatures()) {
            selected.put(feature, row.get(feature));
        }
        return selected;
    }

    private List<Map<String, String>> readRows(java.nio.file.Path path) throws IOException {
        List<Map<String, String>> rows = new ArrayList<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();
        try (CSVParser parser = CSVParser.parse(path, StandardCharsets.UTF_8, format)) {
            for (CSVRecord row : parser) {
                rows.add(new LinkedHashMap<>(row.toMap()));
            }
        }
        return rows;
    }

    private double number(Map<String, String> row, String column) {
        return Double.parseDouble(row.get(column));
    }
}
