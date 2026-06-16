package zw.ac.msu.gmbdss.lagged;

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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

public final class LaggedDatasetBuilder {
    public LaggedPreparedData storageHotspot(
            int preprocessingEndYear,
            IntPredicate trainingYears,
            IntPredicate evaluationYears) throws IOException {
        return build(
                FeatureCatalog.storageHotspot(),
                "depot_id",
                "storage_hotspot_label",
                true,
                preprocessingEndYear,
                trainingYears,
                evaluationYears,
                "next-month-storage-hotspot");
    }

    public LaggedPreparedData distributionEfficiency(
            int preprocessingEndYear,
            IntPredicate trainingYears,
            IntPredicate evaluationYears) throws IOException {
        return build(
                FeatureCatalog.distributionEfficiency(),
                "depot_id|product_id",
                "distribution_efficiency_pct",
                false,
                preprocessingEndYear,
                trainingYears,
                evaluationYears,
                "next-month-distribution-efficiency");
    }

    private LaggedPreparedData build(
            ModelFeaturePlan plan,
            String keyMode,
            String targetColumn,
            boolean classification,
            int preprocessingEndYear,
            IntPredicate trainingYears,
            IntPredicate evaluationYears,
            String relationName) throws IOException {
        PreprocessingModel preprocessing = new PreprocessingPipeline().fit(
                plan,
                row -> Integer.parseInt(row.get("year")) <= preprocessingEndYear);
        Instances header = header(preprocessing, targetColumn, classification, relationName);
        Map<String, Map<String, String>> rows = rowsByKeyAndDate(plan, keyMode);
        Instances training = new Instances(header, 4096);
        training.setRelationName(relationName + "-training");
        Instances evaluation = new Instances(header, 1024);
        evaluation.setRelationName(relationName + "-evaluation");

        for (Map<String, String> row : rows.values()) {
            LocalDate date = LocalDate.parse(row.get("record_date"));
            Map<String, String> next = rows.get(key(row, keyMode, date.plusMonths(1)));
            if (next == null) {
                continue;
            }
            int year = date.getYear();
            if (trainingYears.test(year)) {
                training.add(instance(preprocessing, header, row, next, targetColumn, classification));
            } else if (evaluationYears.test(year)) {
                evaluation.add(instance(preprocessing, header, row, next, targetColumn, classification));
            }
        }
        if (training.isEmpty() || evaluation.isEmpty()) {
            throw new IllegalStateException("Lagged dataset has empty training or evaluation split.");
        }
        return new LaggedPreparedData(preprocessing, training, evaluation);
    }

    private Instances header(
            PreprocessingModel preprocessing,
            String targetColumn,
            boolean classification,
            String relationName) {
        ArrayList<Attribute> attributes = new ArrayList<>();
        for (String outputColumn : preprocessing.outputColumns()) {
            attributes.add(new Attribute(outputColumn));
        }
        if (classification) {
            attributes.add(new Attribute(targetColumn, List.of("Normal", "Hotspot")));
        } else {
            attributes.add(new Attribute(targetColumn));
        }
        Instances header = new Instances(relationName, attributes, 0);
        header.setClassIndex(header.numAttributes() - 1);
        return header;
    }

    private DenseInstance instance(
            PreprocessingModel preprocessing,
            Instances header,
            Map<String, String> current,
            Map<String, String> next,
            String targetColumn,
            boolean classification) {
        double[] transformed = preprocessing.transform(current);
        double[] values = new double[transformed.length + 1];
        System.arraycopy(transformed, 0, values, 0, transformed.length);
        values[values.length - 1] = classification
                ? Integer.parseInt(next.get(targetColumn))
                : Double.parseDouble(next.get(targetColumn));
        DenseInstance instance = new DenseInstance(1.0, values);
        instance.setDataset(header);
        return instance;
    }

    private Map<String, Map<String, String>> rowsByKeyAndDate(
            ModelFeaturePlan plan,
            String keyMode) throws IOException {
        Map<String, Map<String, String>> rows = new LinkedHashMap<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();
        try (CSVParser parser = CSVParser.parse(plan.dataset(), StandardCharsets.UTF_8, format)) {
            for (CSVRecord row : parser) {
                Map<String, String> values = new LinkedHashMap<>(row.toMap());
                LocalDate date = LocalDate.parse(values.get("record_date"));
                rows.put(key(values, keyMode, date), values);
            }
        }
        return rows;
    }

    private String key(Map<String, String> row, String keyMode, LocalDate date) {
        String entity = "depot_id|product_id".equals(keyMode)
                ? row.get("depot_id") + "|" + row.get("product_id")
                : row.get("depot_id");
        return entity + "|" + date;
    }
}
