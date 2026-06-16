package zw.ac.msu.gmbdss.demand;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import zw.ac.msu.gmbdss.baseline.RegressionMetrics;
import zw.ac.msu.gmbdss.preprocessing.NumericStatistics;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class DemandLstmReport {
    public void print(DemandLstmTrainingResult result, PrintStream output) {
        output.println("============================================================");
        output.println("STAGE 6: DL4J LSTM INPUT DEMAND FORECASTING");
        output.println("============================================================");
        output.println("Forecast horizon: one month ahead");
        output.printf("Historical lookback: %d months%n", result.lookbackMonths());
        output.printf("Features at each month: %d%n", result.inputFeatureCount());
        output.println("Inputs: past demand, selling price, rainfall, temperature, opening stock, month sine/cosine");

        DemandLstmConfiguration configuration = result.selectedConfiguration();
        output.println();
        output.println("SELECTED LSTM SETTINGS FROM 2024 VALIDATION");
        output.printf("Hidden LSTM units: %d%n", configuration.hiddenUnits());
        output.printf("Epochs:            %d%n", configuration.epochs());
        output.printf("Batch size:        %d%n", configuration.batchSize());
        output.printf("Learning rate:     %.4f%n", configuration.learningRate());
        output.printf("Candidate networks:%d%n", result.candidates().size());
        output.printf("Training examples: %,d%n", result.tuningTrainingExamples());
        output.printf("Validation examples:%,d%n", result.validationExamples());
        printMetrics("Validation 2024", result.validationMetrics(), output);

        output.println();
        output.println("FINAL UNTOUCHED TEST: 2025");
        output.printf("Final training examples: %,d%n", result.finalTrainingExamples());
        output.printf("Final test examples:     %,d%n", result.finalTestExamples());
        printMetrics("Final test 2025", result.finalTestMetrics(), output);

        RegressionMetrics test = result.finalTestMetrics();
        output.println();
        output.println("COMPARISON WITH STAGE 4 DEMAND BASELINE");
        output.println("Baseline 2025: MAE 117.518 | RMSE 231.792 | R-squared 0.9049 | MAPE 15.98%");
        output.printf("LSTM 2025:     MAE %,.3f | RMSE %,.3f | R-squared %.4f | MAPE %.2f%%%n",
                test.mae(), test.rmse(), test.rSquared(), test.mapePercent());
        output.println(test.mae() < 117.518
                ? "The LSTM improved on baseline MAE."
                : "The LSTM did not beat baseline MAE; the simpler seasonal baseline remains stronger.");
        output.println("Saved DL4J model: " + result.modelPath());
    }

    public void save(DemandLstmTrainingResult result, Path reportDirectory) throws IOException {
        Files.createDirectories(reportDirectory);
        saveCandidates(result, reportDirectory.resolve("stage_06_lstm_tuning_results.csv"));
        saveMetrics(result, reportDirectory.resolve("stage_06_lstm_final_metrics.csv"));
        saveMetadata(result, reportDirectory.resolve("stage_06_lstm_model_metadata.csv"));
    }

    private void saveCandidates(DemandLstmTrainingResult result, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "hidden_units", "epochs", "batch_size", "learning_rate",
                        "mae", "rmse", "r_squared", "mape_percent", "selected")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            for (DemandLstmCandidateResult candidate : result.candidates()) {
                DemandLstmConfiguration configuration = candidate.configuration();
                RegressionMetrics metrics = candidate.validationMetrics();
                printer.printRecord(
                        configuration.hiddenUnits(), configuration.epochs(), configuration.batchSize(),
                        configuration.learningRate(), metrics.mae(), metrics.rmse(),
                        metrics.rSquared(), metrics.mapePercent(),
                        configuration.equals(result.selectedConfiguration()));
            }
        }
    }

    private void saveMetrics(DemandLstmTrainingResult result, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("period", "observations", "mae", "rmse", "r_squared", "mape_percent")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            metricsRow(printer, "validation_2024", result.validationMetrics());
            metricsRow(printer, "final_test_2025", result.finalTestMetrics());
        }
    }

    private void saveMetadata(DemandLstmTrainingResult result, Path path) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("item", "mean", "standard_deviation", "description")
                .get();
        try (CSVPrinter printer = printer(path, format)) {
            DemandScalingModel scaling = result.finalScaling();
            stats(printer, "log1p_demand", scaling.logDemandStatistics(), "Demand and target scaling");
            stats(printer, "selling_price", scaling.sellingPriceStatistics(), "USD selling price");
            stats(printer, "rainfall", scaling.rainfallStatistics(), "Monthly rainfall mm");
            stats(printer, "temperature", scaling.temperatureStatistics(), "Average temperature C");
            stats(printer, "log1p_opening_stock", scaling.logOpeningStockStatistics(), "Opening stock scaling");
            printer.printRecord("lookback_months", result.lookbackMonths(), "", "Sequence length");
            printer.printRecord("hidden_units", result.selectedConfiguration().hiddenUnits(), "", "Selected LSTM width");
            printer.printRecord("epochs", result.selectedConfiguration().epochs(), "", "Training passes");
        }
    }

    private void metricsRow(CSVPrinter printer, String period, RegressionMetrics metrics)
            throws IOException {
        printer.printRecord(
                period, metrics.observations(), metrics.mae(), metrics.rmse(),
                metrics.rSquared(), metrics.mapePercent());
    }

    private void stats(
            CSVPrinter printer,
            String name,
            NumericStatistics statistics,
            String description) throws IOException {
        printer.printRecord(name, statistics.mean(), statistics.standardDeviation(), description);
    }

    private void printMetrics(String label, RegressionMetrics metrics, PrintStream output) {
        output.printf("%s (%d examples): MAE %,.3f | RMSE %,.3f | R-squared %.4f | MAPE %.2f%%%n",
                label, metrics.observations(), metrics.mae(), metrics.rmse(),
                metrics.rSquared(), metrics.mapePercent());
    }

    private CSVPrinter printer(Path path, CSVFormat format) throws IOException {
        return new CSVPrinter(Files.newBufferedWriter(path, StandardCharsets.UTF_8), format);
    }
}
