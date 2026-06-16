package zw.ac.msu.gmbdss.lagged;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import weka.classifiers.trees.RandomForest;
import weka.core.Instances;
import weka.core.SerializationHelper;
import zw.ac.msu.gmbdss.baseline.ClassificationMetrics;
import zw.ac.msu.gmbdss.baseline.RegressionMetrics;
import zw.ac.msu.gmbdss.efficiency.EfficiencyForestConfiguration;
import zw.ac.msu.gmbdss.efficiency.EfficiencyRandomForestTrainer;
import zw.ac.msu.gmbdss.hotspot.HotspotEvaluation;
import zw.ac.msu.gmbdss.hotspot.HotspotModelConfiguration;
import zw.ac.msu.gmbdss.hotspot.HotspotRandomForestTrainer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class LaggedNextMonthTrainer {
    private final LaggedDatasetBuilder datasets = new LaggedDatasetBuilder();
    private final HotspotRandomForestTrainer hotspotTrainer = new HotspotRandomForestTrainer();
    private final EfficiencyRandomForestTrainer efficiencyTrainer = new EfficiencyRandomForestTrainer();

    public LaggedTrainingSummary trainEvaluateAndSave() throws Exception {
        LaggedPreparedData hotspotValidation = datasets.storageHotspot(
                2022,
                year -> year <= 2022,
                year -> year == 2023);
        HotspotModelConfiguration hotspotConfiguration =
                new HotspotModelConfiguration(100, 16, 0.35);
        RandomForest hotspotForest = hotspotTrainer.train(
                hotspotValidation.training(), hotspotConfiguration);
        HotspotEvaluation hotspotEvaluation = hotspotTrainer.evaluate(
                hotspotForest,
                hotspotValidation.evaluation(),
                hotspotConfiguration.probabilityThreshold());

        LaggedPreparedData hotspotFinal = datasets.storageHotspot(
                2024,
                year -> year <= 2024,
                year -> year == 2025);
        RandomForest finalHotspotForest = hotspotTrainer.train(
                hotspotFinal.training(), hotspotConfiguration);
        saveHotspot(finalHotspotForest, hotspotFinal.training(), hotspotConfiguration);

        LaggedPreparedData efficiencyValidation = datasets.distributionEfficiency(
                2023,
                year -> year <= 2023,
                year -> year == 2024);
        EfficiencyForestConfiguration efficiencyConfiguration =
                new EfficiencyForestConfiguration(50, 10);
        RandomForest efficiencyForest = efficiencyTrainer.train(
                efficiencyValidation.training(), efficiencyConfiguration);
        RegressionMetrics efficiencyMetrics = efficiencyTrainer.evaluate(
                efficiencyForest, efficiencyValidation.evaluation());

        LaggedPreparedData efficiencyFinal = datasets.distributionEfficiency(
                2024,
                year -> year <= 2024,
                year -> year == 2025);
        RandomForest finalEfficiencyForest = efficiencyTrainer.train(
                efficiencyFinal.training(), efficiencyConfiguration);
        saveEfficiency(finalEfficiencyForest, efficiencyFinal.training());

        LaggedTrainingSummary summary = new LaggedTrainingSummary(
                hotspotEvaluation.metrics(),
                hotspotEvaluation.rocAuc(),
                hotspotConfiguration.probabilityThreshold(),
                hotspotValidation.training().numInstances(),
                hotspotValidation.evaluation().numInstances(),
                efficiencyMetrics,
                efficiencyValidation.training().numInstances(),
                efficiencyValidation.evaluation().numInstances());
        saveReport(summary);
        return summary;
    }

    private void saveHotspot(
            RandomForest forest,
            Instances training,
            HotspotModelConfiguration configuration) throws Exception {
        Path model = LaggedModelPaths.hotspotModel();
        Files.createDirectories(model.getParent());
        SerializationHelper.writeAll(
                model.toString(),
                new Object[]{forest, new Instances(training, 0), configuration.probabilityThreshold()});
    }

    private void saveEfficiency(RandomForest forest, Instances training) throws Exception {
        Path model = LaggedModelPaths.efficiencyModel();
        Files.createDirectories(model.getParent());
        SerializationHelper.writeAll(
                model.toString(),
                new Object[]{forest, new Instances(training, 0)});
    }

    private void saveReport(LaggedTrainingSummary summary) throws Exception {
        Path report = Path.of("reports", "stage_12_lagged_next_month_metrics.csv")
                .toAbsolutePath()
                .normalize();
        Files.createDirectories(report.getParent());
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader("model", "metric", "value")
                .get();
        try (CSVPrinter printer = new CSVPrinter(
                Files.newBufferedWriter(report, StandardCharsets.UTF_8), format)) {
            ClassificationMetrics hotspot = summary.hotspotMetrics();
            printer.printRecord("Next-month storage hotspot", "accuracy", hotspot.accuracy());
            printer.printRecord("Next-month storage hotspot", "precision", hotspot.precision());
            printer.printRecord("Next-month storage hotspot", "recall", hotspot.recall());
            printer.printRecord("Next-month storage hotspot", "f1", hotspot.f1Score());
            printer.printRecord("Next-month storage hotspot", "balanced_accuracy", hotspot.balancedAccuracy());
            printer.printRecord("Next-month storage hotspot", "roc_auc", summary.hotspotRocAuc());
            printer.printRecord("Next-month storage hotspot", "threshold", summary.hotspotThreshold());
            printer.printRecord("Next-month storage hotspot", "training_rows", summary.hotspotTrainingRows());
            printer.printRecord("Next-month storage hotspot", "evaluation_rows", summary.hotspotEvaluationRows());

            RegressionMetrics efficiency = summary.efficiencyMetrics();
            printer.printRecord("Next-month distribution efficiency", "mae", efficiency.mae());
            printer.printRecord("Next-month distribution efficiency", "rmse", efficiency.rmse());
            printer.printRecord("Next-month distribution efficiency", "r_squared", efficiency.rSquared());
            printer.printRecord("Next-month distribution efficiency", "mape_percent", efficiency.mapePercent());
            printer.printRecord("Next-month distribution efficiency", "training_rows", summary.efficiencyTrainingRows());
            printer.printRecord("Next-month distribution efficiency", "evaluation_rows", summary.efficiencyEvaluationRows());
        }
    }
}
