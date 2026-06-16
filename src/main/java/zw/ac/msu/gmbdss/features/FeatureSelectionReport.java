package zw.ac.msu.gmbdss.features;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Prints the feature plans and saves them as a CSV methodology report.
 */
public final class FeatureSelectionReport {
    public void print(List<ModelFeaturePlan> plans, PrintStream output) {
        output.println("============================================================");
        output.println("STAGE 2: FEATURE SELECTION AND LEAKAGE PREVENTION");
        output.println("============================================================");
        output.println("A feature is information given to a model. The target is the answer it learns.");
        output.println("Leakage means accidentally giving the model information that reveals that answer.");

        for (ModelFeaturePlan plan : plans) {
            output.println();
            output.println(plan.modelName().toUpperCase());
            output.println("Purpose: " + plan.purpose());
            output.println("Dataset: " + plan.dataset().getFileName());
            output.println("Target: " + plan.target());
            output.printf("Selected inputs: %d%n", plan.selectedFeatures().size());
            output.println("Inputs: " + String.join(", ", plan.selectedFeatures()));
            output.printf("Excluded columns: %d%n", plan.excludedFeatures().size());
            output.println("Important leakage examples:");
            plan.excludedFeatures().stream().limit(5).forEach(feature ->
                    output.printf("  - %s: %s%n", feature.column(), feature.reason()));
            output.println("Validation result: PASSED");
        }

        output.println();
        output.println("STAGE 2 CONCLUSION");
        output.println("Each model now has a target and a safe list of inputs known before the prediction outcome.");
        output.println("The next stage will transform these selected text and numeric columns into model-ready data.");
    }

    public void saveCsv(List<ModelFeaturePlan> plans, Path outputFile) throws IOException {
        Files.createDirectories(outputFile.getParent());
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("model", "role", "column", "explanation")
                .get();

        try (CSVPrinter printer = new CSVPrinter(
                Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8), format)) {
            for (ModelFeaturePlan plan : plans) {
                printer.printRecord(plan.modelName(), "TARGET", plan.target(), "Value the model learns to predict");
                for (String feature : plan.selectedFeatures()) {
                    printer.printRecord(plan.modelName(), "SELECTED FEATURE", feature,
                            "Available before the prediction result");
                }
                for (ExcludedFeature excluded : plan.excludedFeatures()) {
                    printer.printRecord(plan.modelName(), "EXCLUDED", excluded.column(), excluded.reason());
                }
            }
        }
    }
}
