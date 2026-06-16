package zw.ac.msu.gmbdss.efficiency;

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
import java.util.function.IntPredicate;

/**
 * Converts leakage-safe Stage 3 features into Weka regression instances.
 */
public final class EfficiencyDatasetBuilder {
    private static final String YEAR_COLUMN = "year";
    private static final String TARGET_COLUMN = "distribution_efficiency_pct";

    public PreparedEfficiencyData prepare(
            int preprocessingEndYear,
            IntPredicate trainingYears,
            IntPredicate evaluationYears,
            String relationPrefix) throws IOException {
        ModelFeaturePlan plan = FeatureCatalog.distributionEfficiency();
        PreprocessingModel preprocessing = new PreprocessingPipeline().fit(
                plan,
                row -> Integer.parseInt(row.get(YEAR_COLUMN)) <= preprocessingEndYear);

        Instances header = createHeader(preprocessing, relationPrefix);
        Instances training = load(
                preprocessing, header, trainingYears, relationPrefix + "-training");
        Instances evaluation = load(
                preprocessing, header, evaluationYears, relationPrefix + "-evaluation");
        return new PreparedEfficiencyData(preprocessing, training, evaluation);
    }

    private Instances createHeader(PreprocessingModel preprocessing, String relationName) {
        ArrayList<Attribute> attributes = new ArrayList<>();
        for (String outputColumn : preprocessing.outputColumns()) {
            attributes.add(new Attribute(outputColumn));
        }
        attributes.add(new Attribute(TARGET_COLUMN));

        Instances header = new Instances(relationName, attributes, 0);
        header.setClassIndex(header.numAttributes() - 1);
        return header;
    }

    private Instances load(
            PreprocessingModel preprocessing,
            Instances header,
            IntPredicate yearSelector,
            String relationName) throws IOException {
        Instances instances = new Instances(header, 4096);
        instances.setRelationName(relationName);

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();
        try (CSVParser parser = CSVParser.parse(
                preprocessing.plan().dataset(), StandardCharsets.UTF_8, format)) {
            for (CSVRecord row : parser) {
                int year = Integer.parseInt(row.get(YEAR_COLUMN));
                if (!yearSelector.test(year)) {
                    continue;
                }
                double[] transformed = preprocessing.transform(row);
                double[] values = new double[transformed.length + 1];
                System.arraycopy(transformed, 0, values, 0, transformed.length);
                values[values.length - 1] = parseTarget(row);
                instances.add(new DenseInstance(1.0, values));
            }
        }
        return instances;
    }

    private double parseTarget(CSVRecord row) {
        try {
            return Double.parseDouble(row.get(TARGET_COLUMN));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Invalid efficiency target at CSV row " + row.getRecordNumber() + ".",
                    exception);
        }
    }

    public record PreparedEfficiencyData(
            PreprocessingModel preprocessingModel,
            Instances training,
            Instances evaluation) {
    }
}
