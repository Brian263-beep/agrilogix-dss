package zw.ac.msu.gmbdss.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Stage9PredictionReport {
    public void save(
            Stage9DemoData demo,
            DemandForecastResult demand,
            HotspotPredictionResult hotspot,
            EfficiencyPredictionResult efficiency,
            Path reportPath) throws IOException {
        Files.createDirectories(reportPath.toAbsolutePath().normalize().getParent());
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader(
                        "objective", "entity", "prediction", "decision_band",
                        "actual_test_value", "recommendation")
                .get();
        try (CSVPrinter printer = new CSVPrinter(
                Files.newBufferedWriter(reportPath, StandardCharsets.UTF_8), format)) {
            printer.printRecord(
                    "Input Demand Forecasting",
                    demand.depotId() + " / " + demand.productId(),
                    demand.forecastUnits(),
                    demand.forecastMonth(),
                    demo.actualDemandUnits(),
                    demand.recommendation());
            printer.printRecord(
                    "Storage Hotspot Identification",
                    hotspot.depotId(),
                    hotspot.hotspotProbability(),
                    hotspot.riskLevel(),
                    demo.actualHotspotLabel(),
                    hotspot.recommendation());
            printer.printRecord(
                    "Distribution Efficiency Prediction",
                    efficiency.depotId() + " / " + efficiency.productId(),
                    efficiency.predictedEfficiencyPercent(),
                    efficiency.performanceBand(),
                    demo.actualEfficiencyPercent(),
                    efficiency.recommendation());
        }
    }
}
