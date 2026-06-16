package zw.ac.msu.gmbdss.efficiency;

import weka.classifiers.trees.RandomForest;
import weka.core.Instances;
import weka.core.SerializationHelper;
import zw.ac.msu.gmbdss.baseline.RegressionMetrics;

import java.nio.file.Files;
import java.nio.file.Path;

public final class EfficiencyModelService {
    private final EfficiencyDatasetBuilder datasetBuilder = new EfficiencyDatasetBuilder();
    private final EfficiencyRandomForestTrainer trainer = new EfficiencyRandomForestTrainer();

    public EfficiencyTrainingResult trainEvaluateAndSave(Path modelPath) throws Exception {
        EfficiencyDatasetBuilder.PreparedEfficiencyData validationData = datasetBuilder.prepare(
                2023,
                year -> year <= 2023,
                year -> year == 2024,
                "efficiency-validation");
        EfficiencyRandomForestTrainer.TuningResult tuning = trainer.tune(
                validationData.training(), validationData.evaluation());
        EfficiencyForestConfiguration selected = tuning.bestCandidate().configuration();

        EfficiencyDatasetBuilder.PreparedEfficiencyData finalData = datasetBuilder.prepare(
                2024,
                year -> year <= 2024,
                year -> year == 2025,
                "efficiency-final");
        RandomForest finalForest = trainer.train(finalData.training(), selected);
        RegressionMetrics finalMetrics = trainer.evaluate(
                finalForest, finalData.evaluation());

        Files.createDirectories(modelPath.toAbsolutePath().normalize().getParent());
        Instances emptyHeader = new Instances(finalData.training(), 0);
        SerializationHelper.writeAll(
                modelPath.toString(),
                new Object[]{finalForest, emptyHeader});
        Object[] restored = SerializationHelper.readAll(modelPath.toString());
        if (restored.length != 2
                || !(restored[0] instanceof RandomForest)
                || !(restored[1] instanceof Instances)) {
            throw new IllegalStateException("The saved efficiency model could not be verified.");
        }

        return new EfficiencyTrainingResult(
                selected,
                tuning.candidates(),
                tuning.bestCandidate().validationMetrics(),
                finalMetrics,
                validationData.training().numInstances(),
                validationData.evaluation().numInstances(),
                finalData.training().numInstances(),
                finalData.evaluation().numInstances(),
                finalData.training().numAttributes() - 1,
                finalData.preprocessingModel(),
                modelPath.toAbsolutePath().normalize());
    }
}
