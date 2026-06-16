package zw.ac.msu.gmbdss.service;

import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.util.ModelSerializer;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;
import weka.classifiers.trees.RandomForest;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;
import weka.core.SerializationHelper;
import zw.ac.msu.gmbdss.demand.DemandScalingLoader;
import zw.ac.msu.gmbdss.demand.DemandScalingModel;
import zw.ac.msu.gmbdss.demand.DemandSequenceBuilder;
import zw.ac.msu.gmbdss.features.FeatureCatalog;
import zw.ac.msu.gmbdss.features.ModelFeaturePlan;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingModel;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingPipeline;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Loads the approved Stage 8 models and exposes prediction methods for a Java DSS.
 */
public final class GmbDecisionSupportService {
    private static final int FINAL_TRAINING_YEAR = 2024;
    private static final double HOTSPOT_THRESHOLD = 0.5;

    private final MultiLayerNetwork demandNetwork;
    private final DemandScalingModel demandScaling;
    private final LoadedForest hotspotForest;
    private final LoadedForest efficiencyForest;
    private final PreprocessingModel hotspotPreprocessing;
    private final PreprocessingModel efficiencyPreprocessing;

    public GmbDecisionSupportService() throws Exception {
        this(Path.of("models").toAbsolutePath().normalize());
    }

    public GmbDecisionSupportService(Path modelDirectory) throws Exception {
        Path models = modelDirectory.toAbsolutePath().normalize();
        demandNetwork = ModelSerializer.restoreMultiLayerNetwork(
                requireModel(models.resolve("input_demand_lstm.zip")).toFile());
        demandScaling = new DemandScalingLoader().load(FINAL_TRAINING_YEAR);
        hotspotForest = loadForest(models.resolve("storage_hotspot_random_forest.model"));
        efficiencyForest = loadForest(models.resolve("distribution_efficiency_random_forest.model"));

        PreprocessingPipeline pipeline = new PreprocessingPipeline();
        hotspotPreprocessing = pipeline.fit(
                FeatureCatalog.storageHotspot(),
                row -> Integer.parseInt(row.get("year")) <= FINAL_TRAINING_YEAR);
        efficiencyPreprocessing = pipeline.fit(
                FeatureCatalog.distributionEfficiency(),
                row -> Integer.parseInt(row.get("year")) <= FINAL_TRAINING_YEAR);

        verifyHeader(hotspotPreprocessing, hotspotForest.header(), "hotspot");
        verifyHeader(efficiencyPreprocessing, efficiencyForest.header(), "efficiency");
    }

    public DemandForecastResult forecastDemand(DemandForecastRequest request) {
        validateDemandRequest(request);
        INDArray features = Nd4j.create(
                1,
                DemandSequenceBuilder.INPUT_FEATURES,
                DemandSequenceBuilder.LOOKBACK_MONTHS);

        for (int time = 0; time < request.history().size(); time++) {
            DemandHistoryPoint point = request.history().get(time);
            int month = point.date().getMonthValue();
            features.putScalar(0, 0, time, demandScaling.scaleDemand(point.demandUnits()));
            features.putScalar(0, 1, time, demandScaling.scaleSellingPrice(point.sellingPriceUsd()));
            features.putScalar(0, 2, time, demandScaling.scaleRainfall(point.rainfallMm()));
            features.putScalar(0, 3, time, demandScaling.scaleTemperature(point.averageTemperatureC()));
            features.putScalar(0, 4, time, demandScaling.scaleOpeningStock(point.openingStockUnits()));
            features.putScalar(0, 5, time, Math.sin(2.0 * Math.PI * month / 12.0));
            features.putScalar(0, 6, time, Math.cos(2.0 * Math.PI * month / 12.0));
        }

        demandNetwork.rnnClearPreviousState();
        INDArray output = demandNetwork.output(features, false);
        double scaledForecast = output.getDouble(
                0, 0, DemandSequenceBuilder.LOOKBACK_MONTHS - 1);
        double forecast = demandScaling.unscaleDemand(scaledForecast);
        LocalDate forecastMonth = request.history()
                .get(request.history().size() - 1).date().plusMonths(1);

        return new DemandForecastResult(
                request.depotId(),
                request.productId(),
                forecastMonth,
                forecast,
                "Use approximately " + Math.round(forecast)
                        + " units as the starting demand-planning quantity, then review local events and stock policy.");
    }

    public HotspotPredictionResult identifyStorageHotspot(Map<String, ?> operationalInputs)
            throws Exception {
        requireFeatures(FeatureCatalog.storageHotspot(), operationalInputs);
        Instance instance = createInstance(
                hotspotPreprocessing.transform(operationalInputs), hotspotForest.header());
        double probability = hotspotForest.forest().distributionForInstance(instance)[1];

        String riskLevel;
        boolean review;
        String recommendation;
        if (probability >= HOTSPOT_THRESHOLD) {
            riskLevel = "HIGH";
            review = true;
            recommendation = "Escalate for staff review and check current capacity, inbound grain, and transfer options.";
        } else if (probability >= 0.25) {
            riskLevel = "WATCH";
            review = true;
            recommendation = "Place the depot on the watch list and ask staff to verify storage conditions.";
        } else {
            riskLevel = "LOW";
            review = false;
            recommendation = "Continue normal monitoring; the pilot model can still miss real hotspots.";
        }

        return new HotspotPredictionResult(
                textValue(operationalInputs, "depot_id"),
                probability,
                riskLevel,
                review,
                recommendation);
    }

    public EfficiencyPredictionResult predictDistributionEfficiency(
            Map<String, ?> operationalInputs) throws Exception {
        requireFeatures(FeatureCatalog.distributionEfficiency(), operationalInputs);
        Instance instance = createInstance(
                efficiencyPreprocessing.transform(operationalInputs), efficiencyForest.header());
        double predicted = efficiencyForest.forest().classifyInstance(instance);
        predicted = Math.max(0.0, Math.min(100.0, predicted));

        String band;
        String recommendation;
        if (predicted >= 95.0) {
            band = "STRONG";
            recommendation = "The delivery plan is expected to perform strongly; continue routine monitoring.";
        } else if (predicted >= 90.0) {
            band = "ACCEPTABLE";
            recommendation = "The plan is acceptable, but review delivery days, trips, and available stock.";
        } else {
            band = "NEEDS_ATTENTION";
            recommendation = "Review the distribution plan before approval, especially trips, timing, and stock availability.";
        }

        return new EfficiencyPredictionResult(
                textValue(operationalInputs, "depot_id"),
                textValue(operationalInputs, "product_id"),
                predicted,
                band,
                recommendation);
    }

    private LoadedForest loadForest(Path path) throws Exception {
        Path model = requireModel(path);
        Object[] objects = SerializationHelper.readAll(model.toString());
        if (objects.length != 2
                || !(objects[0] instanceof RandomForest forest)
                || !(objects[1] instanceof Instances header)) {
            throw new IllegalStateException("Invalid Weka model bundle: " + model);
        }
        header.setClassIndex(header.numAttributes() - 1);
        return new LoadedForest(forest, header);
    }

    private Path requireModel(Path model) {
        if (!Files.isRegularFile(model)) {
            throw new IllegalStateException("Required trained model was not found: " + model);
        }
        return model;
    }

    private void verifyHeader(
            PreprocessingModel preprocessing,
            Instances header,
            String modelName) {
        if (header.numAttributes() != preprocessing.outputColumns().size() + 1) {
            throw new IllegalStateException("The " + modelName + " model header has the wrong size.");
        }
        for (int index = 0; index < preprocessing.outputColumns().size(); index++) {
            String expected = preprocessing.outputColumns().get(index);
            String actual = header.attribute(index).name();
            if (!expected.equals(actual)) {
                throw new IllegalStateException(
                        "The " + modelName + " preprocessing order differs at '" + expected + "'.");
            }
        }
    }

    private Instance createInstance(double[] transformed, Instances savedHeader) {
        double[] values = new double[transformed.length + 1];
        System.arraycopy(transformed, 0, values, 0, transformed.length);
        values[values.length - 1] = Double.NaN;
        DenseInstance instance = new DenseInstance(1.0, values);
        instance.setDataset(savedHeader);
        instance.setClassMissing();
        return instance;
    }

    private void requireFeatures(ModelFeaturePlan plan, Map<String, ?> values) {
        if (values == null) {
            throw new IllegalArgumentException(plan.modelName() + " inputs must not be null.");
        }
        List<String> missing = plan.selectedFeatures().stream()
                .filter(feature -> !values.containsKey(feature))
                .toList();
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException(
                    plan.modelName() + " is missing required inputs: " + String.join(", ", missing));
        }
    }

    private String textValue(Map<String, ?> values, String name) {
        Object value = values.get(name);
        return value == null ? "" : value.toString();
    }

    private void validateDemandRequest(DemandForecastRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Demand forecast request must not be null.");
        }
        if (request.depotId() == null || request.depotId().isBlank()
                || request.productId() == null || request.productId().isBlank()) {
            throw new IllegalArgumentException("Demand forecasting requires a depot ID and product ID.");
        }
        if (request.history().size() != DemandSequenceBuilder.LOOKBACK_MONTHS) {
            throw new IllegalArgumentException("Demand forecasting requires exactly 12 monthly history records.");
        }

        LocalDate expected = request.history().get(0).date();
        for (DemandHistoryPoint point : request.history()) {
            if (point.date() == null || !point.date().equals(expected)) {
                throw new IllegalArgumentException("Demand history must contain 12 consecutive months in date order.");
            }
            requireNonNegative(point.demandUnits(), "demand units");
            requireNonNegative(point.sellingPriceUsd(), "selling price");
            requireNonNegative(point.rainfallMm(), "rainfall");
            requireFinite(point.averageTemperatureC(), "average temperature");
            requireNonNegative(point.openingStockUnits(), "opening stock");
            expected = expected.plusMonths(1);
        }
    }

    private void requireNonNegative(double value, String name) {
        requireFinite(value, name);
        if (value < 0.0) {
            throw new IllegalArgumentException(name + " must not be negative.");
        }
    }

    private void requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a finite number.");
        }
    }

    private record LoadedForest(RandomForest forest, Instances header) {
    }
}
