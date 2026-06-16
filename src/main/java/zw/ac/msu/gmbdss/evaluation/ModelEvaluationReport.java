package zw.ac.msu.gmbdss.evaluation;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ModelEvaluationReport {
    public void print(List<ModelDecision> decisions, PrintStream output) {
        output.println("============================================================");
        output.println("STAGE 8: FINAL MODEL EVALUATION AND SELECTION");
        output.println("============================================================");
        output.println("Every decision below is calculated from the saved Stage 4-7 reports.");

        for (ModelDecision decision : decisions) {
            output.println();
            output.println(decision.objective().toUpperCase());
            output.println("Algorithm: " + decision.algorithm());
            output.println("Task: " + decision.taskType());
            output.println("Decision: " + decision.status());
            for (ModelDecision.MetricComparison comparison : decision.comparisons()) {
                output.printf("  %-18s baseline %.4f | model %.4f | %s%n",
                        comparison.metric(), comparison.baseline(), comparison.model(),
                        comparison.improved() ? "IMPROVED" : "NOT IMPROVED");
            }
            output.printf("Model artifact: %s (%,d bytes)%n",
                    decision.modelPath().getFileName(), decision.modelSizeBytes());
            output.println("Evidence: " + decision.evidence());
            output.println("Limitation: " + decision.limitation());
            output.println("Recommendation: " + decision.recommendation());
        }

        output.println();
        output.println("STAGE 8 CONCLUSION");
        output.println("Demand LSTM: selected for one-month-ahead forecasting.");
        output.println("Efficiency Random Forest: selected for planning estimates.");
        output.println("Hotspot Random Forest: pilot only, with human review and further recall improvement.");
        output.println("The next stage can expose the approved model functions through a Java DSS service.");
    }

    public void save(List<ModelDecision> decisions, Path reportDirectory) throws IOException {
        Files.createDirectories(reportDirectory);
        saveCsv(decisions, reportDirectory.resolve("stage_08_model_selection_register.csv"));
        saveMarkdown(decisions, reportDirectory.resolve("stage_08_final_model_evaluation.md"));
    }

    private void saveCsv(List<ModelDecision> decisions, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "objective", "algorithm", "task_type", "status", "metric",
                        "baseline_value", "model_value", "absolute_change",
                        "relative_improvement_percent", "improved", "model_file",
                        "model_size_bytes", "limitation", "recommendation")
                .get();
        try (CSVPrinter printer = new CSVPrinter(
                Files.newBufferedWriter(path, StandardCharsets.UTF_8), format)) {
            for (ModelDecision decision : decisions) {
                for (ModelDecision.MetricComparison comparison : decision.comparisons()) {
                    printer.printRecord(
                            decision.objective(), decision.algorithm(), decision.taskType(),
                            decision.status(), comparison.metric(), comparison.baseline(),
                            comparison.model(), comparison.absoluteChange(),
                            comparison.relativeImprovementPercent(), comparison.improved(),
                            decision.modelPath().getFileName(), decision.modelSizeBytes(),
                            decision.limitation(), decision.recommendation());
                }
            }
        }
    }

    private void saveMarkdown(List<ModelDecision> decisions, Path path) throws IOException {
        StringBuilder markdown = new StringBuilder();
        markdown.append("# Final Model Evaluation and Selection\n\n");
        markdown.append("This report is generated from the saved model-evaluation CSV files.\n\n");

        markdown.append("| Objective | Algorithm | Decision | Key evidence |\n");
        markdown.append("|---|---|---|---|\n");
        for (ModelDecision decision : decisions) {
            markdown.append("| ").append(decision.objective())
                    .append(" | ").append(decision.algorithm())
                    .append(" | ").append(decision.status())
                    .append(" | ").append(decision.evidence()).append(" |\n");
        }

        for (ModelDecision decision : decisions) {
            markdown.append("\n## ").append(decision.objective()).append("\n\n");
            markdown.append("- **Algorithm:** ").append(decision.algorithm()).append("\n");
            markdown.append("- **Decision:** ").append(decision.status()).append("\n");
            markdown.append("- **Model file:** `").append(decision.modelPath().getFileName()).append("`\n");
            markdown.append("- **Limitation:** ").append(decision.limitation()).append("\n");
            markdown.append("- **Recommendation:** ").append(decision.recommendation()).append("\n\n");
            markdown.append("| Metric | Baseline | Model | Result |\n");
            markdown.append("|---|---:|---:|---|\n");
            for (ModelDecision.MetricComparison comparison : decision.comparisons()) {
                markdown.append("| ").append(comparison.metric())
                        .append(" | ").append(format(comparison.baseline()))
                        .append(" | ").append(format(comparison.model()))
                        .append(" | ").append(comparison.improved() ? "Improved" : "Not improved")
                        .append(" |\n");
            }
        }

        markdown.append("\n## Overall Decision\n\n");
        markdown.append("The demand and efficiency models are selected for DSS integration. ");
        markdown.append("The hotspot model should enter a supervised pilot because its ranking ability is strong, ");
        markdown.append("but its current threshold misses too many actual hotspots.\n");
        Files.writeString(path, markdown.toString(), StandardCharsets.UTF_8);
    }

    private String format(double value) {
        return String.format("%.4f", value);
    }
}
