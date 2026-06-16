package zw.ac.msu.gmbdss.hotspot;

import weka.classifiers.trees.RandomForest;
import weka.core.Instances;
import weka.core.SerializationHelper;

import java.nio.file.Files;
import java.nio.file.Path;

public final class HotspotModelService {
    private final HotspotDatasetBuilder datasetBuilder = new HotspotDatasetBuilder();
    private final HotspotRandomForestTrainer trainer = new HotspotRandomForestTrainer();

    public HotspotTrainingResult trainEvaluateAndSave(Path modelPath) throws Exception {
        HotspotDatasetBuilder.PreparedHotspotData tuningData = datasetBuilder.prepare(
                2022,
                year -> year <= 2022,
                year -> year == 2023,
                "hotspot-tuning");
        HotspotRandomForestTrainer.TuningResult tuning = trainer.tune(
                tuningData.training(), tuningData.evaluation());
        HotspotModelConfiguration selected = tuning.bestCandidate().configuration();

        HotspotDatasetBuilder.PreparedHotspotData auditData = datasetBuilder.prepare(
                2023,
                year -> year <= 2023,
                year -> year == 2024,
                "hotspot-2024-audit",
                tuningData.hotspotWeight());
        RandomForest auditForest = trainer.train(auditData.training(), selected);
        HotspotEvaluation auditEvaluation = trainer.evaluate(
                auditForest, auditData.evaluation(), selected.probabilityThreshold());

        HotspotDatasetBuilder.PreparedHotspotData finalData = datasetBuilder.prepare(
                2024,
                year -> year <= 2024,
                year -> year == 2025,
                "hotspot-final",
                tuningData.hotspotWeight());
        RandomForest finalForest = trainer.train(finalData.training(), selected);
        HotspotEvaluation finalEvaluation = trainer.evaluate(
                finalForest, finalData.evaluation(), selected.probabilityThreshold());

        Files.createDirectories(modelPath.toAbsolutePath().normalize().getParent());
        Instances emptyHeader = new Instances(finalData.training(), 0);
        SerializationHelper.writeAll(
                modelPath.toString(),
                new Object[]{finalForest, emptyHeader});
        Object[] savedObjects = SerializationHelper.readAll(modelPath.toString());
        if (savedObjects.length != 2
                || !(savedObjects[0] instanceof RandomForest)
                || !(savedObjects[1] instanceof Instances)) {
            throw new IllegalStateException("The saved Weka model could not be verified.");
        }

        return new HotspotTrainingResult(
                selected,
                tuning.candidates(),
                tuning.bestCandidate().validationEvaluation(),
                auditEvaluation,
                finalEvaluation,
                tuningData.hotspotWeight(),
                auditData.hotspotWeight(),
                finalData.hotspotWeight(),
                finalData.training().numInstances(),
                finalData.evaluation().numInstances(),
                finalData.training().numAttributes() - 1,
                finalData.preprocessingModel(),
                modelPath.toAbsolutePath().normalize());
    }
}
