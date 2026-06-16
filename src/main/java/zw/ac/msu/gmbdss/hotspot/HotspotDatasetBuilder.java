package zw.ac.msu.gmbdss.hotspot;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instances;
import zw.ac.msu.gmbdss.features.FeatureCatalog;
import zw.ac.msu.gmbdss.features.ModelFeaturePlan;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingModel;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingPipeline;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * Uses the Stage 3 preprocessing rules to produce Weka datasets.
 */
public final class HotspotDatasetBuilder {
    private static final String YEAR_COLUMN = "year";
    private static final String TARGET_COLUMN = "storage_hotspot_label";

    public PreparedHotspotData prepare(
            int preprocessingEndYear,
            IntPredicate trainingYears,
            IntPredicate evaluationYears,
            String relationPrefix) throws IOException {
        return prepare(
                preprocessingEndYear,
                trainingYears,
                evaluationYears,
                relationPrefix,
                null);
    }

    public PreparedHotspotData prepare(
            int preprocessingEndYear,
            IntPredicate trainingYears,
            IntPredicate evaluationYears,
            String relationPrefix,
            Double fixedHotspotWeight) throws IOException {
        ModelFeaturePlan plan = FeatureCatalog.storageHotspot();
        PreprocessingPipeline preprocessing = new PreprocessingPipeline();
        PreprocessingModel model = preprocessing.fit(
                plan,
                row -> Integer.parseInt(row.get(YEAR_COLUMN)) <= preprocessingEndYear);

        Instances header = createHeader(model, relationPrefix);
        Instances training = load(model, header, trainingYears, relationPrefix + "-training");
        Instances evaluation = load(model, header, evaluationYears, relationPrefix + "-evaluation");
        double positiveWeight = applyTrainingWeights(training, fixedHotspotWeight);

        return new PreparedHotspotData(model, training, evaluation, positiveWeight);
    }

    private Instances createHeader(PreprocessingModel model, String relationName) {
        ArrayList<Attribute> attributes = new ArrayList<>();
        for (String outputColumn : model.outputColumns()) {
            attributes.add(new Attribute(outputColumn));
        }
        attributes.add(new Attribute(TARGET_COLUMN, List.of("Normal", "Hotspot")));

        Instances header = new Instances(relationName, attributes, 0);
        header.setClassIndex(header.numAttributes() - 1);
        return header;
    }

    private Instances load(
            PreprocessingModel model,
            Instances header,
            IntPredicate yearSelector,
            String relationName) throws IOException {
        Instances instances = new Instances(header, 1024);
        instances.setRelationName(relationName);

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();
        try (CSVParser parser = CSVParser.parse(
                model.plan().dataset(), StandardCharsets.UTF_8, format)) {
            for (CSVRecord row : parser) {
                int year = Integer.parseInt(row.get(YEAR_COLUMN));
                if (!yearSelector.test(year)) {
                    continue;
                }
                double[] transformed = model.transform(row);
                double[] values = new double[transformed.length + 1];
                System.arraycopy(transformed, 0, values, 0, transformed.length);
                values[values.length - 1] = Integer.parseInt(row.get(TARGET_COLUMN));
                instances.add(new DenseInstance(1.0, values));
            }
        }
        return instances;
    }

    private double applyTrainingWeights(Instances training, Double fixedHotspotWeight) {
        long normal = 0;
        long hotspot = 0;
        for (int index = 0; index < training.numInstances(); index++) {
            if ((int) training.instance(index).classValue() == 1) {
                hotspot++;
            } else {
                normal++;
            }
        }
        if (normal == 0 || hotspot == 0) {
            throw new IllegalArgumentException("Training data must contain Normal and Hotspot rows.");
        }

        double positiveWeight = fixedHotspotWeight == null
                ? (double) normal / hotspot
                : fixedHotspotWeight;
        for (int index = 0; index < training.numInstances(); index++) {
            if ((int) training.instance(index).classValue() == 1) {
                training.instance(index).setWeight(positiveWeight);
            }
        }
        return positiveWeight;
    }

    public record PreparedHotspotData(
            PreprocessingModel preprocessingModel,
            Instances training,
            Instances evaluation,
            double hotspotWeight) {
    }
}
