package zw.ac.msu.gmbdss.gui;

import zw.ac.msu.gmbdss.service.DemandForecastResult;
import zw.ac.msu.gmbdss.service.NextMonthPredictionResult;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import java.awt.Component;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

final class ReportExportService {

    private static final DateTimeFormatter FILE_TIME =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private static final DateTimeFormatter DISPLAY_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private ReportExportService() {
    }

    static void exportDemandForecast(Component parent, DemandForecastResult result) {
        if (result == null) {
            showNoReport(parent);
            return;
        }

        String report = """
                AGRILOGIX DSS - DEMAND FORECAST REPORT
                ======================================

                Generated At: %s
                Report Type: Input Demand Forecast

                Depot ID: %s
                Product ID: %s
                Forecast Month: %s
                Predicted Demand: %,.0f units

                Recommendation:
                %s

                Governance Note:
                This report supports agricultural demand planning. It should be reviewed together with stock levels,
                procurement lead time, local events, and operational judgement.
                """.formatted(
                DISPLAY_TIME.format(LocalDateTime.now()),
                result.depotId(),
                result.productId(),
                result.forecastMonth(),
                result.forecastUnits(),
                result.recommendation());

        exportText(parent, "forecast_report", report);
    }

    static void exportOperationalReport(
            Component parent,
            String reportType,
            RecommendationView view,
            ExecutiveInsight insight) {

        if (view == null || insight == null) {
            showNoReport(parent);
            return;
        }

        String report = """
                AGRILOGIX DSS - OPERATIONAL MODEL REPORT
                ========================================

                Generated At: %s
                Report Type: %s

                Headline:
                %s

                Main Value:
                %s

                Status:
                %s

                Recommendation:
                %s

                Executive Narrative:
                %s

                Priority Action:
                %s

                Governance Note:
                %s
                """.formatted(
                DISPLAY_TIME.format(LocalDateTime.now()),
                reportType,
                view.headline(),
                view.value(),
                view.status(),
                view.explanation(),
                insight.narrative(),
                insight.action(),
                insight.note());

        String filePrefix = reportType
                .toLowerCase()
                .replace(" ", "_")
                .replace("-", "_");

        exportText(parent, filePrefix + "_report", report);
    }

    static void exportExecutiveSummary(Component parent, NextMonthPredictionResult result) {
        if (result == null) {
            showNoReport(parent);
            return;
        }

        String report = """
                AGRILOGIX DSS - EXECUTIVE SUMMARY REPORT
                ========================================

                Generated At: %s
                Report Type: 25-Day Next-Month Executive Summary

                Observation Month: %s
                Prediction Month: %s

                DEMAND FORECAST
                ---------------
                Depot ID: %s
                Product ID: %s
                Predicted Demand: %,.0f units
                Recommendation: %s

                STORAGE HOTSPOT
                ---------------
                Depot ID: %s
                Hotspot Probability: %.2f%%
                Risk Level: %s
                Human Review Required: %s
                Recommendation: %s

                DISTRIBUTION EFFICIENCY
                -----------------------
                Depot ID: %s
                Product ID: %s
                Predicted Efficiency: %.2f%%
                Performance Band: %s
                Recommendation: %s

                METHODOLOGICAL WARNING
                ----------------------
                %s

                Executive Note:
                This report combines demand, storage, and distribution outputs into one decision-support summary.
                It should be used to support management discussion, not to replace human approval.
                """.formatted(
                DISPLAY_TIME.format(LocalDateTime.now()),
                result.observationMonth(),
                result.predictionMonth(),

                result.demandForecast().depotId(),
                result.demandForecast().productId(),
                result.demandForecast().forecastUnits(),
                result.demandForecast().recommendation(),

                result.hotspotPrediction().depotId(),
                result.hotspotPrediction().hotspotProbability() * 100.0,
                result.hotspotPrediction().riskLevel(),
                result.hotspotPrediction().humanReviewRequired() ? "YES" : "NO",
                result.hotspotPrediction().recommendation(),

                result.efficiencyPrediction().depotId(),
                result.efficiencyPrediction().productId(),
                result.efficiencyPrediction().predictedEfficiencyPercent(),
                result.efficiencyPrediction().performanceBand().replace('_', ' '),
                result.efficiencyPrediction().recommendation(),

                result.methodologicalWarning());

        exportText(parent, "executive_summary_report", report);
    }

    private static void exportText(Component parent, String filePrefix, String report) {
        try {
            Path reportsDirectory = Path.of("reports").toAbsolutePath().normalize();
            Files.createDirectories(reportsDirectory);

            JFileChooser chooser = new JFileChooser(reportsDirectory.toFile());
            chooser.setDialogTitle("Save report");
            chooser.setSelectedFile(new File(
                    filePrefix + "_" + FILE_TIME.format(LocalDateTime.now()) + ".txt"));

            int option = chooser.showSaveDialog(parent);

            if (option != JFileChooser.APPROVE_OPTION) {
                return;
            }

            Path selectedFile = chooser.getSelectedFile().toPath();

            Files.writeString(selectedFile, report, StandardCharsets.UTF_8);

            JOptionPane.showMessageDialog(
                    parent,
                    "Report exported successfully:\n\n" + selectedFile,
                    "Report exported",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (IOException exception) {
            JOptionPane.showMessageDialog(
                    parent,
                    "The report could not be exported.\n\n" + exception.getMessage(),
                    "Report export error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private static void showNoReport(Component parent) {
        JOptionPane.showMessageDialog(
                parent,
                "Please generate a prediction first, then export the report.",
                "No report available",
                JOptionPane.INFORMATION_MESSAGE);
    }
}