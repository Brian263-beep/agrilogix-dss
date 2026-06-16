package zw.ac.msu.gmbdss.preprocessing;

import org.apache.commons.csv.CSVRecord;
import zw.ac.msu.gmbdss.features.ModelFeaturePlan;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stores preprocessing rules learned from training data and applies them unchanged.
 */
public final class PreprocessingModel {
    public static final String MISSING_CATEGORY = "__MISSING__";
    public static final String UNKNOWN_CATEGORY = "__UNKNOWN__";

    private final ModelFeaturePlan plan;
    private final Map<String, NumericStatistics> numericStatistics;
    private final Map<String, List<String>> categoryValues;
    private final List<String> outputColumns;

    public PreprocessingModel(
            ModelFeaturePlan plan,
            Map<String, NumericStatistics> numericStatistics,
            Map<String, List<String>> categoryValues) {
        this.plan = plan;
        this.numericStatistics = Map.copyOf(numericStatistics);

        Map<String, List<String>> copiedCategories = new LinkedHashMap<>();
        categoryValues.forEach((feature, values) ->
                copiedCategories.put(feature, List.copyOf(values)));
        this.categoryValues = Map.copyOf(copiedCategories);
        this.outputColumns = createOutputColumns();
    }

    public ModelFeaturePlan plan() {
        return plan;
    }

    public Map<String, NumericStatistics> numericStatistics() {
        return numericStatistics;
    }

    public Map<String, List<String>> categoryValues() {
        return categoryValues;
    }

    public List<String> outputColumns() {
        return outputColumns;
    }

    public int numericFeatureCount() {
        return numericStatistics.size();
    }

    public int categoricalFeatureCount() {
        return categoryValues.size();
    }

    public boolean isKnownCategory(String feature, String rawValue) {
        String normalized = normalizeCategory(rawValue);
        return MISSING_CATEGORY.equals(normalized)
                || categoryValues.get(feature).contains(normalized);
    }

    public double[] transform(CSVRecord row) {
        Map<String, String> values = new LinkedHashMap<>();
        for (String feature : plan.selectedFeatures()) {
            values.put(feature, row.get(feature));
        }
        return transform(values);
    }

    /**
     * Applies the learned preprocessing rules to values supplied by an application form or API.
     */
    public double[] transform(Map<String, ?> row) {
        double[] transformed = new double[outputColumns.size()];
        int position = 0;

        for (String feature : plan.selectedFeatures()) {
            Object raw = row.get(feature);
            String rawValue = raw == null ? null : raw.toString();
            if (FeatureSchema.kindOf(feature) == FeatureKind.NUMERIC) {
                NumericStatistics statistics = numericStatistics.get(feature);
                double value = parseOrImpute(rawValue, statistics.mean(), feature);
                transformed[position++] = statistics.scale(value);
            } else {
                String value = normalizeCategory(rawValue);
                List<String> categories = categoryValues.get(feature);
                if (!categories.contains(value)) {
                    value = UNKNOWN_CATEGORY;
                }
                for (String category : categories) {
                    transformed[position++] = category.equals(value) ? 1.0 : 0.0;
                }
            }
        }
        return transformed;
    }

    private List<String> createOutputColumns() {
        List<String> columns = new ArrayList<>();
        for (String feature : plan.selectedFeatures()) {
            if (FeatureSchema.kindOf(feature) == FeatureKind.NUMERIC) {
                columns.add(feature + "__zscore");
            } else {
                for (String category : categoryValues.get(feature)) {
                    columns.add(feature + "=" + category);
                }
            }
        }
        return List.copyOf(columns);
    }

    private String normalizeCategory(String rawValue) {
        return rawValue == null || rawValue.isBlank()
                ? MISSING_CATEGORY
                : rawValue.trim();
    }

    private double parseOrImpute(
            String rawValue,
            double imputedValue,
            String feature) {
        if (rawValue == null || rawValue.isBlank()) {
            return imputedValue;
        }
        try {
            return Double.parseDouble(rawValue);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Expected a number in '" + feature + "', but found '" + rawValue + "'.",
                    exception);
        }
    }
}
