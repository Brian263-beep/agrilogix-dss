package zw.ac.msu.gmbdss.baseline;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Displays and saves the minimum performance standards for future ML models.
 */
public final class BaselineReport {
    public void print(
            List<RegressionBaselineResult> regressionResults,
            ClassificationBaselineResult classificationResult,
            PrintStream output) {
        output.println("============================================================");
        output.println("STAGE 4: BASELINE MODELS");
        output.println("============================================================");
        output.println("A baseline is a simple reference rule, not the final machine-learning model.");
        output.println("Future models should improve on these validation and test scores.");

        for (RegressionBaselineResult result : regressionResults) {
            output.println();
            output.println(result.modelName().toUpperCase());
            output.println("Target: " + result.target());
            output.println("Rule: " + result.rule());
            output.printf("Historical groups learned: %,d%n", result.learnedGroups());
            for (String split : List.of("validation", "test")) {
                RegressionMetrics metrics = result.metricsBySplit().get(split);
                output.printf("%s (%d rows): MAE %,.3f | RMSE %,.3f | R-squared %.4f | MAPE %.2f%%%n",
                        title(split), metrics.observations(), metrics.mae(), metrics.rmse(),
                        metrics.rSquared(), metrics.mapePercent());
            }
        }

        output.println();
        output.println(classificationResult.modelName().toUpperCase());
        output.println("Target: " + classificationResult.target());
        output.println("Rule: " + classificationResult.rule());
        output.printf("Training normal rows:  %,d%n", classificationResult.trainingNormalCount());
        output.printf("Training hotspot rows: %,d%n", classificationResult.trainingHotspotCount());
        output.printf("Class always predicted: %d (%s)%n",
                classificationResult.predictedClass(),
                classificationResult.predictedClass() == 1 ? "Hotspot" : "Normal");
        for (String split : List.of("validation", "test")) {
            ClassificationMetrics metrics = classificationResult.metricsBySplit().get(split);
            output.printf("%s (%d rows): Accuracy %.2f%% | Precision %.2f%% | Recall %.2f%% | F1 %.2f%% | Balanced accuracy %.2f%%%n",
                    title(split), metrics.observations(), percentage(metrics.accuracy()),
                    percentage(metrics.precision()), percentage(metrics.recall()),
                    percentage(metrics.f1Score()), percentage(metrics.balancedAccuracy()));
            output.printf("  Confusion matrix: TP %d | TN %d | FP %d | FN %d%n",
                    metrics.truePositive(), metrics.trueNegative(),
                    metrics.falsePositive(), metrics.falseNegative());
            if (metrics.truePositive() + metrics.falseNegative() == 0) {
                output.println("  WARNING: This split contains no real hotspot rows, so hotspot recall cannot be tested.");
            }
        }

        output.println();
        output.println("IMPORTANT INTERPRETATION");
        output.println("High hotspot accuracy alone can be misleading because hotspots are uncommon.");
        output.println("A model that always says Normal misses every hotspot, giving hotspot recall of 0%.");
        output.println("Our future classifier must improve recall and F1, not merely report high accuracy.");
        output.println("Because 2024 has no hotspots, classifier tuning will use an earlier temporal fold with both classes.");
        output.println("The 2025 test set remains untouched for the final evaluation.");
        output.println("Stage 4 is complete: the minimum scores to beat are now documented.");
    }

    public void save(
            List<RegressionBaselineResult> regressionResults,
            ClassificationBaselineResult classificationResult,
            Path reportDirectory) throws IOException {
        Files.createDirectories(reportDirectory);
        saveMetrics(regressionResults, classificationResult,
                reportDirectory.resolve("stage_04_baseline_metrics.csv"));
        saveSamples(regressionResults, classificationResult,
                reportDirectory.resolve("stage_04_baseline_prediction_samples.csv"));
    }

    private void saveMetrics(
            List<RegressionBaselineResult> regressionResults,
            ClassificationBaselineResult classificationResult,
            Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "model", "task_type", "split", "observations", "metric", "value")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            for (RegressionBaselineResult result : regressionResults) {
                for (String split : List.of("validation", "test")) {
                    RegressionMetrics metrics = result.metricsBySplit().get(split);
                    metric(printer, result.modelName(), "REGRESSION", split,
                            metrics.observations(), "MAE", metrics.mae());
                    metric(printer, result.modelName(), "REGRESSION", split,
                            metrics.observations(), "RMSE", metrics.rmse());
                    metric(printer, result.modelName(), "REGRESSION", split,
                            metrics.observations(), "R_SQUARED", metrics.rSquared());
                    metric(printer, result.modelName(), "REGRESSION", split,
                            metrics.observations(), "MAPE_PERCENT", metrics.mapePercent());
                }
            }

            for (String split : List.of("validation", "test")) {
                ClassificationMetrics metrics = classificationResult.metricsBySplit().get(split);
                metric(printer, classificationResult.modelName(), "CLASSIFICATION", split,
                        metrics.observations(), "ACCURACY", metrics.accuracy());
                metric(printer, classificationResult.modelName(), "CLASSIFICATION", split,
                        metrics.observations(), "PRECISION", metrics.precision());
                metric(printer, classificationResult.modelName(), "CLASSIFICATION", split,
                        metrics.observations(), "RECALL", metrics.recall());
                metric(printer, classificationResult.modelName(), "CLASSIFICATION", split,
                        metrics.observations(), "F1", metrics.f1Score());
                metric(printer, classificationResult.modelName(), "CLASSIFICATION", split,
                        metrics.observations(), "BALANCED_ACCURACY", metrics.balancedAccuracy());
                metric(printer, classificationResult.modelName(), "CLASSIFICATION", split,
                        metrics.observations(), "TRUE_POSITIVE", metrics.truePositive());
                metric(printer, classificationResult.modelName(), "CLASSIFICATION", split,
                        metrics.observations(), "TRUE_NEGATIVE", metrics.trueNegative());
                metric(printer, classificationResult.modelName(), "CLASSIFICATION", split,
                        metrics.observations(), "FALSE_POSITIVE", metrics.falsePositive());
                metric(printer, classificationResult.modelName(), "CLASSIFICATION", split,
                        metrics.observations(), "FALSE_NEGATIVE", metrics.falseNegative());
            }
        }
    }

    private void saveSamples(
            List<RegressionBaselineResult> regressionResults,
            ClassificationBaselineResult classificationResult,
            Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("model", "split", "actual", "predicted")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            for (RegressionBaselineResult result : regressionResults) {
                for (RegressionBaselineResult.PredictionSample sample : result.samples()) {
                    printer.printRecord(
                            result.modelName(), sample.split(), sample.actual(), sample.predicted());
                }
            }
            for (ClassificationBaselineResult.PredictionSample sample : classificationResult.samples()) {
                printer.printRecord(
                        classificationResult.modelName(), sample.split(), sample.actual(), sample.predicted());
            }
        }
    }

    private void metric(
            CSVPrinter printer,
            String model,
            String type,
            String split,
            long observations,
            String metric,
            double value) throws IOException {
        printer.printRecord(model, type, split, observations, metric, value);
    }

    private CSVPrinter printer(Path path, CSVFormat format) throws IOException {
        return new CSVPrinter(Files.newBufferedWriter(path, StandardCharsets.UTF_8), format);
    }

    private double percentage(double value) {
        return value * 100.0;
    }

    private String title(String text) {
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
