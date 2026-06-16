package zw.ac.msu.gmbdss.demand;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.dataset.DataSet;
import zw.ac.msu.gmbdss.config.ProjectPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * Converts monthly CSV records into 12-month sequences for one-month-ahead forecasting.
 */
public final class DemandSequenceBuilder {
    public static final int LOOKBACK_MONTHS = 12;
    public static final int INPUT_FEATURES = 7;

    public DemandSequenceData build(
            int scalingEndYear,
            IntPredicate trainingTargetYears,
            IntPredicate evaluationTargetYears) throws IOException {
        Map<String, List<DemandObservation>> series = loadSeries();
        DemandScalingModel scaling = fitScaling(series, scalingEndYear);

        List<DemandExample> trainingExamples = createExamples(
                series, scaling, trainingTargetYears);
        List<DemandExample> evaluationExamples = createExamples(
                series, scaling, evaluationTargetYears);

        return new DemandSequenceData(
                toDataSet(trainingExamples),
                toDataSet(evaluationExamples),
                scaling,
                INPUT_FEATURES,
                LOOKBACK_MONTHS,
                trainingExamples.size(),
                evaluationExamples.size());
    }

    private Map<String, List<DemandObservation>> loadSeries() throws IOException {
        Map<String, List<DemandObservation>> series = new LinkedHashMap<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();

        try (CSVParser parser = CSVParser.parse(
                ProjectPaths.mainDataset(), StandardCharsets.UTF_8, format)) {
            for (CSVRecord row : parser) {
                String seriesId = row.get("depot_id") + "|" + row.get("product_id");
                DemandObservation observation = new DemandObservation(
                        seriesId,
                        LocalDate.parse(row.get("record_date")),
                        number(row, "quantity_demanded_units"),
                        number(row, "unit_selling_price_usd"),
                        number(row, "rainfall_mm"),
                        number(row, "average_temperature_c"),
                        number(row, "opening_stock_units"));
                series.computeIfAbsent(seriesId, ignored -> new ArrayList<>()).add(observation);
            }
        }

        series.values().forEach(observations ->
                observations.sort(Comparator.comparing(DemandObservation::date)));
        return series;
    }

    private DemandScalingModel fitScaling(
            Map<String, List<DemandObservation>> series,
            int scalingEndYear) {
        DemandScalingModel scaling = new DemandScalingModel();
        series.values().stream()
                .flatMap(List::stream)
                .filter(observation -> observation.date().getYear() <= scalingEndYear)
                .forEach(scaling::learn);
        return scaling;
    }

    private List<DemandExample> createExamples(
            Map<String, List<DemandObservation>> series,
            DemandScalingModel scaling,
            IntPredicate targetYearSelector) {
        List<DemandExample> examples = new ArrayList<>();
        for (List<DemandObservation> observations : series.values()) {
            for (int targetIndex = LOOKBACK_MONTHS;
                 targetIndex < observations.size();
                 targetIndex++) {
                DemandObservation target = observations.get(targetIndex);
                if (!targetYearSelector.test(target.date().getYear())) {
                    continue;
                }
                verifyConsecutiveHistory(observations, targetIndex);
                double[][] features = new double[INPUT_FEATURES][LOOKBACK_MONTHS];
                for (int time = 0; time < LOOKBACK_MONTHS; time++) {
                    DemandObservation history = observations.get(
                            targetIndex - LOOKBACK_MONTHS + time);
                    int month = history.date().getMonthValue();
                    features[0][time] = scaling.scaleDemand(history.demand());
                    features[1][time] = scaling.scaleSellingPrice(history.sellingPrice());
                    features[2][time] = scaling.scaleRainfall(history.rainfall());
                    features[3][time] = scaling.scaleTemperature(history.temperature());
                    features[4][time] = scaling.scaleOpeningStock(history.openingStock());
                    features[5][time] = Math.sin(2.0 * Math.PI * month / 12.0);
                    features[6][time] = Math.cos(2.0 * Math.PI * month / 12.0);
                }
                examples.add(new DemandExample(
                        features,
                        scaling.scaleDemand(target.demand())));
            }
        }
        return examples;
    }

    private DataSet toDataSet(List<DemandExample> examples) {
        int count = examples.size();
        INDArray features = Nd4j.create(count, INPUT_FEATURES, LOOKBACK_MONTHS);
        INDArray labels = Nd4j.zeros(count, 1, LOOKBACK_MONTHS);
        INDArray labelMask = Nd4j.zeros(count, LOOKBACK_MONTHS);

        for (int exampleIndex = 0; exampleIndex < count; exampleIndex++) {
            DemandExample example = examples.get(exampleIndex);
            for (int feature = 0; feature < INPUT_FEATURES; feature++) {
                for (int time = 0; time < LOOKBACK_MONTHS; time++) {
                    features.putScalar(
                            new int[]{exampleIndex, feature, time},
                            example.features()[feature][time]);
                }
            }
            labels.putScalar(
                    new int[]{exampleIndex, 0, LOOKBACK_MONTHS - 1},
                    example.scaledTarget());
            labelMask.putScalar(exampleIndex, LOOKBACK_MONTHS - 1, 1.0);
        }

        return new DataSet(features, labels, null, labelMask);
    }

    private void verifyConsecutiveHistory(
            List<DemandObservation> observations,
            int targetIndex) {
        LocalDate expected = observations.get(targetIndex).date().minusMonths(LOOKBACK_MONTHS);
        for (int index = targetIndex - LOOKBACK_MONTHS; index < targetIndex; index++) {
            if (!observations.get(index).date().equals(expected)) {
                throw new IllegalArgumentException(
                        "Demand history contains a missing month for series "
                                + observations.get(index).seriesId());
            }
            expected = expected.plusMonths(1);
        }
    }

    private double number(CSVRecord row, String column) {
        try {
            return Double.parseDouble(row.get(column));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Invalid number in '" + column + "' at CSV row "
                            + row.getRecordNumber() + ".",
                    exception);
        }
    }

    private record DemandExample(double[][] features, double scaledTarget) {
    }
}
