package zw.ac.msu.gmbdss.preprocessing;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import zw.ac.msu.gmbdss.features.ModelFeaturePlan;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Learns preprocessing rules from training rows, then applies them to every split.
 */
public final class PreprocessingPipeline {
    private static final String SPLIT_COLUMN = "dataset_split";
    private static final int PREVIEW_ROWS_PER_SPLIT = 2;

    public PreprocessingResult fitAndTransform(ModelFeaturePlan plan) throws IOException {
        PreprocessingModel model = fit(plan);
        return transformAll(model);
    }

    public PreprocessingModel fit(ModelFeaturePlan plan) throws IOException {
        return fit(plan, row -> "train".equals(row.get(SPLIT_COLUMN)));
    }

    public PreprocessingModel fit(
            ModelFeaturePlan plan,
            Predicate<CSVRecord> trainingRowSelector) throws IOException {
        Map<String, NumericStatistics> numericStatistics = new LinkedHashMap<>();
        Map<String, Set<String>> observedCategories = new LinkedHashMap<>();

        for (String feature : plan.selectedFeatures()) {
            if (FeatureSchema.kindOf(feature) == FeatureKind.NUMERIC) {
                numericStatistics.put(feature, new NumericStatistics());
            } else {
                observedCategories.put(feature, new TreeSet<>());
            }
        }

        long trainingRows = 0;
        try (CSVParser parser = open(plan)) {
            for (CSVRecord row : parser) {
                if (!trainingRowSelector.test(row)) {
                    continue;
                }
                trainingRows++;
                learnFromTrainingRow(row, numericStatistics, observedCategories);
            }
        }

        if (trainingRows == 0) {
            throw new IllegalArgumentException(plan.modelName() + " has no training rows.");
        }
        numericStatistics.forEach((feature, statistics) -> {
            if (statistics.count() == 0) {
                throw new IllegalArgumentException(
                        "Numeric feature '" + feature + "' has no usable training values.");
            }
        });

        Map<String, List<String>> categoryValues = new LinkedHashMap<>();
        observedCategories.forEach((feature, values) -> {
            List<String> categories = new ArrayList<>(values);
            if (!categories.contains(PreprocessingModel.MISSING_CATEGORY)) {
                categories.add(PreprocessingModel.MISSING_CATEGORY);
            }
            categories.add(PreprocessingModel.UNKNOWN_CATEGORY);
            categoryValues.put(feature, categories);
        });

        return new PreprocessingModel(plan, numericStatistics, categoryValues);
    }

    private PreprocessingResult transformAll(PreprocessingModel model) throws IOException {
        Map<String, Long> splitCounts = new LinkedHashMap<>();
        Map<String, Integer> previewCounts = new HashMap<>();
        List<PreprocessingResult.TransformedRow> previews = new ArrayList<>();
        double[] trainingSums = new double[model.outputColumns().size()];
        long trainingRows = 0;
        long missingValues = 0;
        long unknownValues = 0;

        try (CSVParser parser = open(model.plan())) {
            for (CSVRecord row : parser) {
                String split = row.get(SPLIT_COLUMN);
                splitCounts.merge(split, 1L, Long::sum);

                for (String feature : model.plan().selectedFeatures()) {
                    String rawValue = row.get(feature);
                    if (rawValue == null || rawValue.isBlank()) {
                        missingValues++;
                    } else if (FeatureSchema.kindOf(feature) == FeatureKind.CATEGORICAL
                            && !model.isKnownCategory(feature, rawValue)) {
                        unknownValues++;
                    }
                }

                double[] features = model.transform(row);
                verifyFinite(features, model.plan().modelName(), row.getRecordNumber());
                double target = parseTarget(row, model.plan().target());

                if ("train".equals(split)) {
                    trainingRows++;
                    for (int index = 0; index < features.length; index++) {
                        trainingSums[index] += features[index];
                    }
                }

                int previewCount = previewCounts.getOrDefault(split, 0);
                if (previewCount < PREVIEW_ROWS_PER_SPLIT) {
                    previews.add(new PreprocessingResult.TransformedRow(split, target, features));
                    previewCounts.put(split, previewCount + 1);
                }
            }
        }

        double largestAbsoluteMean = 0.0;
        for (int index = 0; index < model.outputColumns().size(); index++) {
            if (model.outputColumns().get(index).endsWith("__zscore")) {
                largestAbsoluteMean = Math.max(
                        largestAbsoluteMean,
                        Math.abs(trainingSums[index] / trainingRows));
            }
        }

        return new PreprocessingResult(
                model,
                Map.copyOf(splitCounts),
                missingValues,
                unknownValues,
                largestAbsoluteMean,
                List.copyOf(previews));
    }

    private void learnFromTrainingRow(
            CSVRecord row,
            Map<String, NumericStatistics> numericStatistics,
            Map<String, Set<String>> observedCategories) {
        numericStatistics.forEach((feature, statistics) -> {
            String value = row.get(feature);
            if (value != null && !value.isBlank()) {
                try {
                    statistics.add(Double.parseDouble(value));
                } catch (NumberFormatException exception) {
                    throw new IllegalArgumentException(
                            "Expected a number in '" + feature + "' at CSV row "
                                    + row.getRecordNumber() + ", but found '" + value + "'.",
                            exception);
                }
            }
        });

        observedCategories.forEach((feature, values) -> {
            String value = row.get(feature);
            values.add(value == null || value.isBlank()
                    ? PreprocessingModel.MISSING_CATEGORY
                    : value.trim());
        });
    }

    private CSVParser open(ModelFeaturePlan plan) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();
        return CSVParser.parse(plan.dataset(), StandardCharsets.UTF_8, format);
    }

    private double parseTarget(CSVRecord row, String target) {
        String value = row.get(target);
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Expected a numeric target in '" + target + "' at CSV row "
                            + row.getRecordNumber() + ".",
                    exception);
        }
    }

    private void verifyFinite(double[] values, String modelName, long rowNumber) {
        for (double value : values) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException(
                        modelName + " produced a non-finite value at CSV row " + rowNumber + ".");
            }
        }
    }
}
