package zw.ac.msu.gmbdss.efficiency;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import zw.ac.msu.gmbdss.baseline.RegressionMetrics;
import zw.ac.msu.gmbdss.preprocessing.FeatureKind;
import zw.ac.msu.gmbdss.preprocessing.FeatureSchema;
import zw.ac.msu.gmbdss.preprocessing.NumericStatistics;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingModel;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class EfficiencyModelReport {
    public void print(EfficiencyTrainingResult result, PrintStream output) {
        output.println("============================================================");
        output.println("STAGE 7: RANDOM FOREST DISTRIBUTION EFFICIENCY REGRESSION");
        output.println("============================================================");
        output.println("Algorithm: Weka Random Forest regression");
        output.println("Target: distribution_efficiency_pct");
        output.printf("Machine-readable input columns: %,d%n", result.machineFeatureCount());

        EfficiencyForestConfiguration configuration = result.selectedConfiguration();
        output.println();
        output.println("SELECTED SETTINGS FROM 2024 VALIDATION");
        output.printf("Trees:              %d%n", configuration.trees());
        output.printf("Maximum tree depth: %s%n", configuration.depthDescription());
        output.printf("Candidate forests:  %d%n", result.candidates().size());
        output.printf("Training rows:      %,d%n", result.validationTrainingRows());
        output.printf("Validation rows:    %,d%n", result.validationRows());
        printMetrics("Validation 2024", result.validationMetrics(), output);

        output.println();
        output.println("FINAL UNTOUCHED TEST: 2025");
        output.printf("Final training rows: %,d%n", result.finalTrainingRows());
        output.printf("Final test rows:     %,d%n", result.finalTestRows());
        printMetrics("Final test 2025", result.finalTestMetrics(), output);

        RegressionMetrics test = result.finalTestMetrics();
        output.println();
        output.println("COMPARISON WITH STAGE 4 EFFICIENCY BASELINE");
        output.println("Baseline 2025: MAE 3.342 | RMSE 4.245 | R-squared -0.0752 | MAPE 3.54%");
        output.printf("Random Forest: MAE %,.3f | RMSE %,.3f | R-squared %.4f | MAPE %.2f%%%n",
                test.mae(), test.rmse(), test.rSquared(), test.mapePercent());
        output.println(test.mae() < 3.3419246282267006
                ? "The Random Forest improved on baseline MAE."
                : "The Random Forest did not beat baseline MAE; further feature work is needed.");
        output.println("Saved Weka model: " + result.modelPath());
    }

    public void save(EfficiencyTrainingResult result, Path reportDirectory) throws IOException {
        Files.createDirectories(reportDirectory);
        saveCandidates(result, reportDirectory.resolve("stage_07_efficiency_tuning_results.csv"));
        saveMetrics(result, reportDirectory.resolve("stage_07_efficiency_final_metrics.csv"));
        saveMetadata(result, reportDirectory.resolve("stage_07_efficiency_model_metadata.csv"));
    }

    private void saveCandidates(EfficiencyTrainingResult result, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "trees", "maximum_depth", "mae", "rmse", "r_squared",
                        "mape_percent", "selected")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            for (EfficiencyCandidateResult candidate : result.candidates()) {
                EfficiencyForestConfiguration configuration = candidate.configuration();
                RegressionMetrics metrics = candidate.validationMetrics();
                printer.printRecord(
                        configuration.trees(), configuration.maximumDepth(),
                        metrics.mae(), metrics.rmse(), metrics.rSquared(),
                        metrics.mapePercent(), configuration.equals(result.selectedConfiguration()));
            }
        }
    }

    private void saveMetrics(EfficiencyTrainingResult result, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("period", "observations", "mae", "rmse", "r_squared", "mape_percent")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            metricsRow(printer, "validation_2024", result.validationMetrics());
            metricsRow(printer, "final_test_2025", result.finalTestMetrics());
        }
    }

    private void saveMetadata(EfficiencyTrainingResult result, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("item_type", "name", "value", "extra")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            EfficiencyForestConfiguration configuration = result.selectedConfiguration();
            printer.printRecord("MODEL_SETTING", "trees", configuration.trees(), "");
            printer.printRecord("MODEL_SETTING", "maximum_depth", configuration.maximumDepth(), "0 means unlimited");

            PreprocessingModel preprocessing = result.finalPreprocessingModel();
            for (String feature : preprocessing.plan().selectedFeatures()) {
                if (FeatureSchema.kindOf(feature) == FeatureKind.NUMERIC) {
                    NumericStatistics statistics = preprocessing.numericStatistics().get(feature);
                    printer.printRecord("NUMERIC_FEATURE", feature, statistics.mean(),
                            "standard_deviation=" + statistics.standardDeviation());
                } else {
                    printer.printRecord("CATEGORICAL_FEATURE", feature,
                            String.join("|", preprocessing.categoryValues().get(feature)), "");
                }
            }
        }
    }

    private void metricsRow(CSVPrinter printer, String period, RegressionMetrics metrics)
            throws IOException {
        printer.printRecord(
                period, metrics.observations(), metrics.mae(), metrics.rmse(),
                metrics.rSquared(), metrics.mapePercent());
    }

    private void printMetrics(String label, RegressionMetrics metrics, PrintStream output) {
        output.printf("%s (%d rows): MAE %,.3f | RMSE %,.3f | R-squared %.4f | MAPE %.2f%%%n",
                label, metrics.observations(), metrics.mae(), metrics.rmse(),
                metrics.rSquared(), metrics.mapePercent());
    }

    private CSVPrinter printer(Path path, CSVFormat format) throws IOException {
        return new CSVPrinter(Files.newBufferedWriter(path, StandardCharsets.UTF_8), format);
    }
}
