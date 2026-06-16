package zw.ac.msu.gmbdss.features;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks that a feature plan refers to real columns and does not contain leakage.
 */
public final class FeaturePlanValidator {
    public void validate(ModelFeaturePlan plan) throws IOException {
        if (!Files.isRegularFile(plan.dataset())) {
            throw new IllegalArgumentException("Dataset was not found: " + plan.dataset());
        }

        List<String> headers;
        try (CSVParser parser = CSVParser.parse(
                plan.dataset(),
                StandardCharsets.UTF_8,
                CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get())) {
            headers = parser.getHeaderNames();
        }

        Set<String> selected = new HashSet<>(plan.selectedFeatures());
        if (selected.size() != plan.selectedFeatures().size()) {
            throw new IllegalArgumentException(plan.modelName() + " contains duplicate selected features.");
        }
        if (selected.contains(plan.target())) {
            throw new IllegalArgumentException(plan.modelName() + " includes its target as an input feature.");
        }

        Set<String> excluded = new HashSet<>();
        for (ExcludedFeature feature : plan.excludedFeatures()) {
            if (!excluded.add(feature.column())) {
                throw new IllegalArgumentException(
                        plan.modelName() + " contains duplicate exclusion: " + feature.column());
            }
        }

        Set<String> overlap = new HashSet<>(selected);
        overlap.retainAll(excluded);
        if (!overlap.isEmpty()) {
            throw new IllegalArgumentException(
                    plan.modelName() + " selects columns that are also excluded: " + overlap);
        }

        Set<String> required = new HashSet<>(selected);
        required.add(plan.target());
        required.addAll(excluded);
        required.removeAll(headers);
        if (!required.isEmpty()) {
            throw new IllegalArgumentException(
                    plan.modelName() + " refers to missing dataset columns: " + required);
        }
    }
}
