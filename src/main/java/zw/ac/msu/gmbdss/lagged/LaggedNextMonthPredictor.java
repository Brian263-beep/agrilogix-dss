package zw.ac.msu.gmbdss.lagged;

import weka.classifiers.trees.RandomForest;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;
import weka.core.SerializationHelper;
import zw.ac.msu.gmbdss.features.FeatureCatalog;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingModel;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingPipeline;
import zw.ac.msu.gmbdss.service.EfficiencyPredictionResult;
import zw.ac.msu.gmbdss.service.HotspotPredictionResult;

import java.nio.file.Files;
import java.util.Map;

public final class LaggedNextMonthPredictor {
    private static final int FINAL_TRAINING_YEAR = 2024;

    private final RandomForest hotspotForest;
    private final Instances hotspotHeader;
    private final double hotspotThreshold;
    private final PreprocessingModel hotspotPreprocessing;
    private final RandomForest efficiencyForest;
    private final Instances efficiencyHeader;
    private final PreprocessingModel efficiencyPreprocessing;

    public static boolean savedModelsAvailable() {
        return Files.isRegularFile(LaggedModelPaths.hotspotModel())
                && Files.isRegularFile(LaggedModelPaths.efficiencyModel());
    }

    public LaggedNextMonthPredictor() throws Exception {
        Object[] hotspot = SerializationHelper.readAll(LaggedModelPaths.hotspotModel().toString());
        hotspotForest = (RandomForest) hotspot[0];
        hotspotHeader = (Instances) hotspot[1];
        hotspotHeader.setClassIndex(hotspotHeader.numAttributes() - 1);
        hotspotThreshold = hotspot.length >= 3 ? (double) hotspot[2] : 0.35;

        Object[] efficiency = SerializationHelper.readAll(LaggedModelPaths.efficiencyModel().toString());
        efficiencyForest = (RandomForest) efficiency[0];
        efficiencyHeader = (Instances) efficiency[1];
        efficiencyHeader.setClassIndex(efficiencyHeader.numAttributes() - 1);

        PreprocessingPipeline pipeline = new PreprocessingPipeline();
        hotspotPreprocessing = pipeline.fit(
                FeatureCatalog.storageHotspot(),
                row -> Integer.parseInt(row.get("year")) <= FINAL_TRAINING_YEAR);
        efficiencyPreprocessing = pipeline.fit(
                FeatureCatalog.distributionEfficiency(),
                row -> Integer.parseInt(row.get("year")) <= FINAL_TRAINING_YEAR);
    }

    public HotspotPredictionResult predictHotspot(Map<String, ?> currentMonthInputs)
            throws Exception {
        Instance instance = instance(
                hotspotPreprocessing.transform(currentMonthInputs),
                hotspotHeader);
        double probability = hotspotForest.distributionForInstance(instance)[1];
        String riskLevel;
        boolean review;
        String recommendation;
        if (probability >= hotspotThreshold) {
            riskLevel = "HIGH";
            review = true;
            recommendation = "Escalate for staff review because the lagged next-month model expects elevated storage pressure.";
        } else if (probability >= 0.20) {
            riskLevel = "WATCH";
            review = true;
            recommendation = "Place the depot on the watch list and verify expected inbound movements.";
        } else {
            riskLevel = "LOW";
            review = false;
            recommendation = "Continue normal monitoring while checking any new operational disruptions.";
        }
        return new HotspotPredictionResult(
                text(currentMonthInputs, "depot_id"),
                probability,
                riskLevel,
                review,
                recommendation);
    }

    public EfficiencyPredictionResult predictEfficiency(Map<String, ?> currentMonthInputs)
            throws Exception {
        Instance instance = instance(
                efficiencyPreprocessing.transform(currentMonthInputs),
                efficiencyHeader);
        double predicted = Math.max(0.0, Math.min(100.0, efficiencyForest.classifyInstance(instance)));
        String band;
        String recommendation;
        if (predicted >= 95.0) {
            band = "STRONG";
            recommendation = "The next-month delivery outlook is strong; continue routine monitoring.";
        } else if (predicted >= 90.0) {
            band = "ACCEPTABLE";
            recommendation = "The next-month plan is acceptable, but review trips, delivery days, and stock buffers.";
        } else {
            band = "NEEDS_ATTENTION";
            recommendation = "Revise the next-month delivery plan before approval.";
        }
        return new EfficiencyPredictionResult(
                text(currentMonthInputs, "depot_id"),
                text(currentMonthInputs, "product_id"),
                predicted,
                band,
                recommendation);
    }

    private Instance instance(double[] transformed, Instances header) {
        double[] values = new double[transformed.length + 1];
        System.arraycopy(transformed, 0, values, 0, transformed.length);
        values[values.length - 1] = Double.NaN;
        DenseInstance instance = new DenseInstance(1.0, values);
        instance.setDataset(header);
        instance.setClassMissing();
        return instance;
    }

    private String text(Map<String, ?> values, String key) {
        Object value = values.get(key);
        return value == null ? "" : value.toString();
    }
}
