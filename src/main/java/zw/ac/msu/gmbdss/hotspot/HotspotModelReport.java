package zw.ac.msu.gmbdss.hotspot;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import zw.ac.msu.gmbdss.baseline.ClassificationMetrics;
import zw.ac.msu.gmbdss.preprocessing.FeatureKind;
import zw.ac.msu.gmbdss.preprocessing.FeatureSchema;
import zw.ac.msu.gmbdss.preprocessing.NumericStatistics;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingModel;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class HotspotModelReport {
    public void print(HotspotTrainingResult result, PrintStream output) {
        output.println("============================================================");
        output.println("STAGE 5: RANDOM FOREST STORAGE HOTSPOT MODEL");
        output.println("============================================================");
        output.println("Algorithm: Weka Random Forest binary classifier");
        output.println("Positive class: Hotspot (1)");
        output.println("Class imbalance handling: hotspot training rows receive a larger weight");

        HotspotModelConfiguration configuration = result.selectedConfiguration();
        output.println();
        output.println("SELECTED SETTINGS FROM 2023 INTERNAL VALIDATION");
        output.printf("Trees:                 %d%n", configuration.trees());
        output.printf("Maximum tree depth:    %s%n", configuration.depthDescription());
        output.printf("Hotspot threshold:     %.2f%n", configuration.probabilityThreshold());
        output.printf("Candidate settings:    %d%n", result.candidates().size());
        output.printf("Hotspot class weight:  %.3f%n", result.tuningHotspotWeight());
        printEvaluation("Internal validation 2023", result.internalValidation(), output);

        output.println();
        output.println("2024 NORMAL-ONLY AUDIT");
        printEvaluation("Audit 2024", result.year2024Audit(), output);
        output.println("Warning: 2024 contains no real hotspot rows, so recall and ROC-AUC are unavailable.");

        output.println();
        output.println("FINAL UNTOUCHED TEST: 2025");
        output.printf("Final training rows (2018-2024): %,d%n", result.finalTrainingRows());
        output.printf("Final test rows (2025):          %,d%n", result.finalTestRows());
        output.printf("Machine-readable input columns:  %,d%n", result.machineFeatureCount());
        output.printf("Final hotspot class weight:      %.3f%n", result.finalHotspotWeight());
        printEvaluation("Final test 2025", result.finalTest(), output);

        ClassificationMetrics test = result.finalTest().metrics();
        output.println();
        output.println("COMPARISON WITH STAGE 4 HOTSPOT BASELINE");
        output.println("Baseline test recall: 0.00% | Baseline test F1: 0.00% | Balanced accuracy: 50.00%");
        output.printf("Random Forest recall: %.2f%% | F1: %.2f%% | Balanced accuracy: %.2f%%%n",
                percent(test.recall()), percent(test.f1Score()), percent(test.balancedAccuracy()));
        output.println("The Random Forest is useful only if hotspot detection improves, not merely accuracy.");
        output.println("Saved Weka model: " + result.modelPath());
    }

    public void save(HotspotTrainingResult result, Path reportDirectory) throws IOException {
        Files.createDirectories(reportDirectory);
        saveCandidates(result, reportDirectory.resolve("stage_05_hotspot_tuning_results.csv"));
        saveEvaluations(result, reportDirectory.resolve("stage_05_hotspot_final_metrics.csv"));
        saveMetadata(result, reportDirectory.resolve("stage_05_hotspot_model_metadata.csv"));
    }

    private void saveCandidates(HotspotTrainingResult result, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "trees", "maximum_depth", "threshold", "accuracy", "precision",
                        "recall", "f1", "specificity", "balanced_accuracy", "roc_auc", "selected")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            for (HotspotCandidateResult candidate : result.candidates()) {
                HotspotModelConfiguration configuration = candidate.configuration();
                HotspotEvaluation evaluation = candidate.validationEvaluation();
                ClassificationMetrics metrics = evaluation.metrics();
                printer.printRecord(
                        configuration.trees(), configuration.maximumDepth(),
                        configuration.probabilityThreshold(), metrics.accuracy(),
                        metrics.precision(), metrics.recall(), metrics.f1Score(),
                        metrics.specificity(), metrics.balancedAccuracy(), evaluation.rocAuc(),
                        configuration.equals(result.selectedConfiguration()));
            }
        }
    }

    private void saveEvaluations(HotspotTrainingResult result, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "period", "observations", "tp", "tn", "fp", "fn", "accuracy",
                        "precision", "recall", "f1", "specificity", "balanced_accuracy",
                        "roc_auc", "threshold")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            evaluationRow(printer, "internal_validation_2023", result.internalValidation());
            evaluationRow(printer, "normal_only_audit_2024", result.year2024Audit());
            evaluationRow(printer, "final_test_2025", result.finalTest());
        }
    }

    private void saveMetadata(HotspotTrainingResult result, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("item_type", "name", "value", "extra")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            HotspotModelConfiguration configuration = result.selectedConfiguration();
            printer.printRecord("MODEL_SETTING", "trees", configuration.trees(), "");
            printer.printRecord("MODEL_SETTING", "maximum_depth", configuration.maximumDepth(), "0 means unlimited");
            printer.printRecord("MODEL_SETTING", "probability_threshold", configuration.probabilityThreshold(), "Hotspot when probability is at least this value");
            printer.printRecord("MODEL_SETTING", "class_weight", result.finalHotspotWeight(), "Weight given to each Hotspot training row");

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

    private void evaluationRow(CSVPrinter printer, String period, HotspotEvaluation evaluation)
            throws IOException {
        ClassificationMetrics metrics = evaluation.metrics();
        printer.printRecord(
                period, metrics.observations(), metrics.truePositive(), metrics.trueNegative(),
                metrics.falsePositive(), metrics.falseNegative(), metrics.accuracy(),
                metrics.precision(), metrics.recall(), metrics.f1Score(), metrics.specificity(),
                metrics.balancedAccuracy(), evaluation.rocAuc(), evaluation.threshold());
    }

    private void printEvaluation(String label, HotspotEvaluation evaluation, PrintStream output) {
        ClassificationMetrics metrics = evaluation.metrics();
        output.printf("%s (%d rows)%n", label, metrics.observations());
        output.printf("  Accuracy:          %.2f%%%n", percent(metrics.accuracy()));
        output.printf("  Precision:         %.2f%%%n", percent(metrics.precision()));
        output.printf("  Recall:            %.2f%%%n", percent(metrics.recall()));
        output.printf("  F1-score:          %.2f%%%n", percent(metrics.f1Score()));
        output.printf("  Balanced accuracy: %.2f%%%n", percent(metrics.balancedAccuracy()));
        output.printf("  ROC-AUC:           %s%n",
                Double.isNaN(evaluation.rocAuc()) ? "not available" : String.format("%.4f", evaluation.rocAuc()));
        output.printf("  Confusion matrix:  TP %d | TN %d | FP %d | FN %d%n",
                metrics.truePositive(), metrics.trueNegative(),
                metrics.falsePositive(), metrics.falseNegative());
    }

    private CSVPrinter printer(Path path, CSVFormat format) throws IOException {
        return new CSVPrinter(Files.newBufferedWriter(path, StandardCharsets.UTF_8), format);
    }

    private double percent(double value) {
        return value * 100.0;
    }
}
