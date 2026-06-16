package zw.ac.msu.gmbdss.demand;

import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.util.ModelSerializer;
import zw.ac.msu.gmbdss.baseline.RegressionMetrics;

import java.nio.file.Files;
import java.nio.file.Path;

public final class DemandLstmService {
    private final DemandSequenceBuilder sequenceBuilder = new DemandSequenceBuilder();
    private final DemandLstmTrainer trainer = new DemandLstmTrainer();

    public DemandLstmTrainingResult trainEvaluateAndSave(Path modelPath) throws Exception {
        DemandSequenceData tuningData = sequenceBuilder.build(
                2023,
                year -> year <= 2023,
                year -> year == 2024);
        DemandLstmTrainer.TuningResult tuning = trainer.tune(tuningData);
        DemandLstmConfiguration selected = tuning.bestCandidate().configuration();

        DemandSequenceData finalData = sequenceBuilder.build(
                2024,
                year -> year <= 2024,
                year -> year == 2025);
        MultiLayerNetwork finalNetwork = trainer.trainFinal(finalData, selected);
        RegressionMetrics finalMetrics = trainer.evaluate(
                finalNetwork,
                finalData.evaluation(),
                finalData.scaling(),
                selected.batchSize());

        Files.createDirectories(modelPath.toAbsolutePath().normalize().getParent());
        ModelSerializer.writeModel(finalNetwork, modelPath.toFile(), true);
        MultiLayerNetwork restored = ModelSerializer.restoreMultiLayerNetwork(modelPath.toFile());
        if (restored.getnLayers() != finalNetwork.getnLayers()) {
            throw new IllegalStateException("The saved DL4J model could not be verified.");
        }

        return new DemandLstmTrainingResult(
                selected,
                tuning.candidates(),
                tuning.bestCandidate().validationMetrics(),
                finalMetrics,
                tuningData.trainingExamples(),
                tuningData.evaluationExamples(),
                finalData.trainingExamples(),
                finalData.evaluationExamples(),
                finalData.inputFeatureCount(),
                finalData.lookbackMonths(),
                finalData.scaling(),
                modelPath.toAbsolutePath().normalize());
    }
}
