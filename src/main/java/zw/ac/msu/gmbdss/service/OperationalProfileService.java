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
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Retrieves stable depot and product attributes already known to the DSS.
 */
public final class OperationalProfileService {
    public OperationalProfiles load(String depotId, String productId, LocalDate observationMonth)
            throws IOException {
        Map<String, String> efficiency = findLatest(
                ProjectPaths.mainDataset(), depotId, productId, observationMonth);
        Map<String, String> hotspot = findLatest(
                ProjectPaths.storageDataset(), depotId, null, observationMonth);
        return new OperationalProfiles(
                selected(FeatureCatalog.storageHotspot(), hotspot),
                selected(FeatureCatalog.distributionEfficiency(), efficiency));
    }

    private Map<String, String> findLatest(
            java.nio.file.Path dataset,
            String depotId,
            String productId,
            LocalDate observationMonth) throws IOException {
        Map<String, String> latest = null;
        LocalDate latestDate = null;
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader().setSkipHeaderRecord(true).setTrim(true).get();
        try (CSVParser parser = CSVParser.parse(dataset, StandardCharsets.UTF_8, format)) {
            for (CSVRecord row : parser) {
                LocalDate date = LocalDate.parse(row.get("record_date"));
                boolean productMatches = productId == null
                        || productId.equalsIgnoreCase(row.get("product_id"));
                if (depotId.equalsIgnoreCase(row.get("depot_id"))
                        && productMatches
                        && !date.isAfter(observationMonth)
                        && (latestDate == null || date.isAfter(latestDate))) {
                    latest = new LinkedHashMap<>(row.toMap());
                    latestDate = date;
                }
            }
        }
        if (latest == null) {
            throw new IllegalArgumentException(
                    "No stored operational profile was found for " + depotId
                            + (productId == null ? "" : " / " + productId) + ".");
        }
        return latest;
    }

    private Map<String, Object> selected(ModelFeaturePlan plan, Map<String, String> row) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (String feature : plan.selectedFeatures()) {
            values.put(feature, row.get(feature));
        }
        return values;
    }

    public record OperationalProfiles(
            Map<String, Object> hotspotInputs,
            Map<String, Object> efficiencyInputs) {

        public OperationalProfiles {
            hotspotInputs = Map.copyOf(hotspotInputs);
            efficiencyInputs = Map.copyOf(efficiencyInputs);
        }
    }
}
