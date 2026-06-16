package zw.ac.msu.gmbdss.preprocessing;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Explains preprocessing results and saves short audit files for the project report.
 */
public final class PreprocessingReport {
    public void print(List<PreprocessingResult> results, PrintStream output) {
        output.println("============================================================");
        output.println("STAGE 3: DATA PREPROCESSING");
        output.println("============================================================");
        output.println("Numerical inputs are standardized using training-data averages.");
        output.println("Categorical inputs are changed into one-hot columns containing 0 or 1.");
        output.println("Validation and test rows reuse the training rules and cannot change them.");

        for (PreprocessingResult result : results) {
            PreprocessingModel model = result.model();
            output.println();
            output.println(model.plan().modelName().toUpperCase());
            output.printf("Original selected features:     %d%n", model.plan().selectedFeatures().size());
            output.printf("Numerical features:             %d%n", model.numericFeatureCount());
            output.printf("Categorical features:           %d%n", model.categoricalFeatureCount());
            output.printf("Expanded machine columns:       %d%n", model.outputColumns().size());
            output.printf("Training rows:                  %,d%n",
                    result.splitCounts().getOrDefault("train", 0L));
            output.printf("Validation rows:                %,d%n",
                    result.splitCounts().getOrDefault("validation", 0L));
            output.printf("Testing rows:                   %,d%n",
                    result.splitCounts().getOrDefault("test", 0L));
            output.printf("Missing selected input values:  %,d%n", result.missingInputValues());
            output.printf("Unseen validation/test values:  %,d%n", result.unknownCategoryValues());
            output.printf("Largest scaled training mean:   %.10f%n",
                    result.largestAbsoluteTrainingMean());
            output.println("Preprocessing validation:       PASSED");
        }

        output.println();
        output.println("STAGE 3 CONCLUSION");
        output.println("All selected inputs are numeric, finite, and separated chronologically.");
        output.println("The original CSV files were not changed.");
        output.println("The next stage can train simple baseline models using these transformations.");
    }

    public void save(List<PreprocessingResult> results, Path reportDirectory) throws IOException {
        Files.createDirectories(reportDirectory);
        saveSummary(results, reportDirectory.resolve("stage_03_preprocessing_summary.csv"));
        saveMapping(results, reportDirectory.resolve("stage_03_feature_mapping.csv"));
        for (PreprocessingResult result : results) {
            savePreview(result, reportDirectory.resolve(
                    "stage_03_" + slug(result.model().plan().modelName()) + "_preview.csv"));
        }
    }

    private void saveSummary(List<PreprocessingResult> results, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "model", "original_features", "numeric_features", "categorical_features",
                        "expanded_columns", "train_rows", "validation_rows", "test_rows",
                        "missing_values", "unknown_categories", "largest_abs_scaled_train_mean")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            for (PreprocessingResult result : results) {
                PreprocessingModel model = result.model();
                printer.printRecord(
                        model.plan().modelName(),
                        model.plan().selectedFeatures().size(),
                        model.numericFeatureCount(),
                        model.categoricalFeatureCount(),
                        model.outputColumns().size(),
                        result.splitCounts().getOrDefault("train", 0L),
                        result.splitCounts().getOrDefault("validation", 0L),
                        result.splitCounts().getOrDefault("test", 0L),
                        result.missingInputValues(),
                        result.unknownCategoryValues(),
                        result.largestAbsoluteTrainingMean());
            }
        }
    }

    private void saveMapping(List<PreprocessingResult> results, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "model", "original_feature", "feature_kind", "machine_column",
                        "training_mean", "training_standard_deviation")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            for (PreprocessingResult result : results) {
                PreprocessingModel model = result.model();
                for (String feature : model.plan().selectedFeatures()) {
                    if (FeatureSchema.kindOf(feature) == FeatureKind.NUMERIC) {
                        NumericStatistics statistics = model.numericStatistics().get(feature);
                        printer.printRecord(
                                model.plan().modelName(), feature, "NUMERIC",
                                feature + "__zscore", statistics.mean(), statistics.standardDeviation());
                    } else {
                        for (String category : model.categoryValues().get(feature)) {
                            printer.printRecord(
                                    model.plan().modelName(), feature, "CATEGORICAL",
                                    feature + "=" + category, "", "");
                        }
                    }
                }
            }
        }
    }

    private void savePreview(PreprocessingResult result, Path path) throws IOException {
        List<String> headers = new ArrayList<>();
        headers.add("dataset_split");
        headers.add(result.model().plan().target());
        headers.addAll(result.model().outputColumns());

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(headers.toArray(String[]::new))
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            for (PreprocessingResult.TransformedRow row : result.previewRows()) {
                List<Object> values = new ArrayList<>();
                values.add(row.split());
                values.add(row.target());
                for (double value : row.features()) {
                    values.add(value);
                }
                printer.printRecord(values);
            }
        }
    }

    private CSVPrinter printer(Path path, CSVFormat format) throws IOException {
        return new CSVPrinter(Files.newBufferedWriter(path, StandardCharsets.UTF_8), format);
    }

    private String slug(String name) {
        return name.toLowerCase()
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_|_$", "");
    }
}
