package zw.ac.msu.gmbdss.evaluation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class ModelEvaluationService {
    private static final Path REPORTS = Path.of("reports").toAbsolutePath().normalize();
    private static final Path MODELS = Path.of("models").toAbsolutePath().normalize();

    public List<ModelDecision> evaluateAll() throws IOException {
        MetricTable baseline = MetricTable.readBaseline(
                REPORTS.resolve("stage_04_baseline_metrics.csv"));
        return List.of(
                demandDecision(baseline),
                hotspotDecision(baseline),
                efficiencyDecision(baseline));
    }

    private ModelDecision demandDecision(MetricTable baseline) throws IOException {
        MetricTable model = MetricTable.readRegression(
                REPORTS.resolve("stage_06_lstm_final_metrics.csv"));
        Path artifact = requireModel("input_demand_lstm.zip");

        List<ModelDecision.MetricComparison> comparisons = List.of(
                lowerIsBetter("MAE",
                        baseline.get("Input Demand Forecasting Baseline|test|MAE"),
                        model.get("final_test_2025|MAE")),
                lowerIsBetter("RMSE",
                        baseline.get("Input Demand Forecasting Baseline|test|RMSE"),
                        model.get("final_test_2025|RMSE")),
                higherIsBetter("R_SQUARED",
                        baseline.get("Input Demand Forecasting Baseline|test|R_SQUARED"),
                        model.get("final_test_2025|R_SQUARED")),
                lowerIsBetter("MAPE_PERCENT",
                        baseline.get("Input Demand Forecasting Baseline|test|MAPE_PERCENT"),
                        model.get("final_test_2025|MAPE_PERCENT")));

        return new ModelDecision(
                "Input Demand Forecasting",
                "DL4J LSTM",
                "Regression / time series",
                allImproved(comparisons) ? "SELECTED" : "REVIEW",
                artifact,
                Files.size(artifact),
                comparisons,
                "Improved all four 2025 metrics over the seasonal historical-average baseline.",
                "The improvement is modest and CPU retraining takes about 23 minutes.",
                "Use for one-month-ahead forecasts while retaining the seasonal baseline as a monitoring benchmark.");
    }

    private ModelDecision hotspotDecision(MetricTable baseline) throws IOException {
        MetricTable model = MetricTable.readHotspot(
                REPORTS.resolve("stage_05_hotspot_final_metrics.csv"));
        Path artifact = requireModel("storage_hotspot_random_forest.model");

        List<ModelDecision.MetricComparison> comparisons = List.of(
                higherIsBetter("RECALL",
                        baseline.get("Storage Hotspot Baseline|test|RECALL"),
                        model.get("final_test_2025|RECALL")),
                higherIsBetter("F1",
                        baseline.get("Storage Hotspot Baseline|test|F1"),
                        model.get("final_test_2025|F1")),
                higherIsBetter("BALANCED_ACCURACY",
                        baseline.get("Storage Hotspot Baseline|test|BALANCED_ACCURACY"),
                        model.get("final_test_2025|BALANCED_ACCURACY")),
                higherIsBetter("ACCURACY",
                        baseline.get("Storage Hotspot Baseline|test|ACCURACY"),
                        model.get("final_test_2025|ACCURACY")));

        double recall = model.get("final_test_2025|RECALL");
        String status = recall >= 0.60 ? "SELECTED" : "PILOT_WITH_HUMAN_REVIEW";
        return new ModelDecision(
                "Storage Hotspot Identification",
                "Weka Random Forest",
                "Binary classification",
                status,
                artifact,
                Files.size(artifact),
                comparisons,
                "Beat the always-Normal baseline on recall, F1, balanced accuracy, and test ROC-AUC was 0.9614.",
                "Test recall is only 21.54%, meaning 51 of 65 hotspots were missed at the selected threshold.",
                "Use as a ranked risk alert with staff review, not as an autonomous hotspot decision. Investigate threshold calibration and additional leading indicators.");
    }

    private ModelDecision efficiencyDecision(MetricTable baseline) throws IOException {
        MetricTable model = MetricTable.readRegression(
                REPORTS.resolve("stage_07_efficiency_final_metrics.csv"));
        Path artifact = requireModel("distribution_efficiency_random_forest.model");

        List<ModelDecision.MetricComparison> comparisons = List.of(
                lowerIsBetter("MAE",
                        baseline.get("Distribution Efficiency Baseline|test|MAE"),
                        model.get("final_test_2025|MAE")),
                lowerIsBetter("RMSE",
                        baseline.get("Distribution Efficiency Baseline|test|RMSE"),
                        model.get("final_test_2025|RMSE")),
                higherIsBetter("R_SQUARED",
                        baseline.get("Distribution Efficiency Baseline|test|R_SQUARED"),
                        model.get("final_test_2025|R_SQUARED")),
                lowerIsBetter("MAPE_PERCENT",
                        baseline.get("Distribution Efficiency Baseline|test|MAPE_PERCENT"),
                        model.get("final_test_2025|MAPE_PERCENT")));

        return new ModelDecision(
                "Distribution Efficiency Prediction",
                "Weka Random Forest Regression",
                "Regression",
                allImproved(comparisons) ? "SELECTED" : "REVIEW",
                artifact,
                Files.size(artifact),
                comparisons,
                "Improved all 2025 baseline metrics and changed R-squared from negative to positive 0.1868.",
                "Most efficiency variation remains unexplained and the serialized forest is comparatively large.",
                "Use as a planning estimate with prediction monitoring; collect richer route, vehicle, driver, and disruption data.");
    }

    private ModelDecision.MetricComparison lowerIsBetter(
            String metric,
            double baseline,
            double model) {
        double change = model - baseline;
        double relative = baseline == 0.0 ? Double.NaN : (baseline - model) / Math.abs(baseline) * 100.0;
        return new ModelDecision.MetricComparison(
                metric, baseline, model, change, relative, model < baseline);
    }

    private ModelDecision.MetricComparison higherIsBetter(
            String metric,
            double baseline,
            double model) {
        double change = model - baseline;
        double relative = baseline == 0.0 ? Double.NaN : (model - baseline) / Math.abs(baseline) * 100.0;
        return new ModelDecision.MetricComparison(
                metric, baseline, model, change, relative, model > baseline);
    }

    private boolean allImproved(List<ModelDecision.MetricComparison> comparisons) {
        return comparisons.stream().allMatch(ModelDecision.MetricComparison::improved);
    }

    private Path requireModel(String name) {
        Path path = MODELS.resolve(name);
        if (!Files.isRegularFile(path) || path.toFile().length() == 0) {
            throw new IllegalArgumentException("Required trained model was not found: " + path);
        }
        return path;
    }
}
