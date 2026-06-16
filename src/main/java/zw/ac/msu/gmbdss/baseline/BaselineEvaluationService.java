package zw.ac.msu.gmbdss.baseline;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import zw.ac.msu.gmbdss.config.ProjectPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fits all baselines on training rows and evaluates only validation and test rows.
 */
public final class BaselineEvaluationService {
    private static final String SPLIT_COLUMN = "dataset_split";
    private static final int SAMPLES_PER_SPLIT = 3;

    public RegressionBaselineResult evaluateDemand() throws IOException {
        return evaluateHistoricalAverage(
                "Input Demand Forecasting Baseline",
                ProjectPaths.mainDataset(),
                "quantity_demanded_units",
                List.of("depot_id", "product_id", "month"),
                "Predict the training average for the same depot, product, and calendar month.");
    }

    public RegressionBaselineResult evaluateDistributionEfficiency() throws IOException {
        return evaluateHistoricalAverage(
                "Distribution Efficiency Baseline",
                ProjectPaths.mainDataset(),
                "distribution_efficiency_pct",
                List.of("depot_id", "product_id", "month"),
                "Predict the training average for the same depot, product, and calendar month.");
    }

    public ClassificationBaselineResult evaluateStorageHotspot() throws IOException {
        Path dataset = ProjectPaths.storageDataset();
        String target = "storage_hotspot_label";
        MajorityClassBaseline baseline = new MajorityClassBaseline();

        try (CSVParser parser = open(dataset)) {
            for (CSVRecord row : parser) {
                if ("train".equals(row.get(SPLIT_COLUMN))) {
                    baseline.learn(parseBinaryTarget(row, target));
                }
            }
        }

        Map<String, ClassificationMetricsCalculator> calculators = new LinkedHashMap<>();
        calculators.put("validation", new ClassificationMetricsCalculator());
        calculators.put("test", new ClassificationMetricsCalculator());
        Map<String, Integer> sampleCounts = new LinkedHashMap<>();
        List<ClassificationBaselineResult.PredictionSample> samples = new ArrayList<>();

        int predictedClass = baseline.predict();
        try (CSVParser parser = open(dataset)) {
            for (CSVRecord row : parser) {
                String split = row.get(SPLIT_COLUMN);
                ClassificationMetricsCalculator calculator = calculators.get(split);
                if (calculator == null) {
                    continue;
                }
                int actual = parseBinaryTarget(row, target);
                calculator.add(actual, predictedClass);
                addClassificationSample(samples, sampleCounts, split, actual, predictedClass);
            }
        }

        Map<String, ClassificationMetrics> metrics = new LinkedHashMap<>();
        calculators.forEach((split, calculator) -> metrics.put(split, calculator.result()));

        return new ClassificationBaselineResult(
                "Storage Hotspot Baseline",
                target,
                "Always predict the class that appeared most often in training data.",
                predictedClass,
                baseline.zeroCount(),
                baseline.oneCount(),
                Map.copyOf(metrics),
                List.copyOf(samples));
    }

    private RegressionBaselineResult evaluateHistoricalAverage(
            String modelName,
            Path dataset,
            String target,
            List<String> groupingColumns,
            String rule) throws IOException {
        HistoricalAverageBaseline baseline = new HistoricalAverageBaseline(groupingColumns);

        try (CSVParser parser = open(dataset)) {
            for (CSVRecord row : parser) {
                if ("train".equals(row.get(SPLIT_COLUMN))) {
                    baseline.learn(row, parseRegressionTarget(row, target));
                }
            }
        }

        Map<String, RegressionMetricsCalculator> calculators = new LinkedHashMap<>();
        calculators.put("validation", new RegressionMetricsCalculator());
        calculators.put("test", new RegressionMetricsCalculator());
        Map<String, Integer> sampleCounts = new LinkedHashMap<>();
        List<RegressionBaselineResult.PredictionSample> samples = new ArrayList<>();

        try (CSVParser parser = open(dataset)) {
            for (CSVRecord row : parser) {
                String split = row.get(SPLIT_COLUMN);
                RegressionMetricsCalculator calculator = calculators.get(split);
                if (calculator == null) {
                    continue;
                }
                double actual = parseRegressionTarget(row, target);
                double predicted = baseline.predict(row);
                calculator.add(actual, predicted);
                addRegressionSample(samples, sampleCounts, split, actual, predicted);
            }
        }

        Map<String, RegressionMetrics> metrics = new LinkedHashMap<>();
        calculators.forEach((split, calculator) -> metrics.put(split, calculator.result()));

        return new RegressionBaselineResult(
                modelName,
                target,
                rule,
                baseline.learnedGroupCount(),
                Map.copyOf(metrics),
                List.copyOf(samples));
    }

    private void addRegressionSample(
            List<RegressionBaselineResult.PredictionSample> samples,
            Map<String, Integer> counts,
            String split,
            double actual,
            double predicted) {
        int count = counts.getOrDefault(split, 0);
        if (count < SAMPLES_PER_SPLIT) {
            samples.add(new RegressionBaselineResult.PredictionSample(split, actual, predicted));
            counts.put(split, count + 1);
        }
    }

    private void addClassificationSample(
            List<ClassificationBaselineResult.PredictionSample> samples,
            Map<String, Integer> counts,
            String split,
            int actual,
            int predicted) {
        int count = counts.getOrDefault(split, 0);
        if (count < SAMPLES_PER_SPLIT) {
            samples.add(new ClassificationBaselineResult.PredictionSample(split, actual, predicted));
            counts.put(split, count + 1);
        }
    }

    private CSVParser open(Path dataset) throws IOException {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();
        return CSVParser.parse(dataset, StandardCharsets.UTF_8, format);
    }

    private double parseRegressionTarget(CSVRecord row, String target) {
        try {
            return Double.parseDouble(row.get(target));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Invalid regression target in '" + target + "' at CSV row "
                            + row.getRecordNumber() + ".",
                    exception);
        }
    }

    private int parseBinaryTarget(CSVRecord row, String target) {
        try {
            int value = Integer.parseInt(row.get(target));
            if (value != 0 && value != 1) {
                throw new NumberFormatException("Not a binary value");
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Invalid binary target in '" + target + "' at CSV row "
                            + row.getRecordNumber() + ".",
                    exception);
        }
    }
}
