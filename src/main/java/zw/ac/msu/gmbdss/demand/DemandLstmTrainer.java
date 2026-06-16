package zw.ac.msu.gmbdss.demand;

import org.deeplearning4j.datasets.iterator.utilty.ListDataSetIterator;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.layers.LSTM;
import org.deeplearning4j.nn.conf.layers.RnnOutputLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.deeplearning4j.nn.weights.WeightInit;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.DataSet;
import org.nd4j.linalg.dataset.api.iterator.DataSetIterator;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;
import zw.ac.msu.gmbdss.baseline.RegressionMetrics;
import zw.ac.msu.gmbdss.baseline.RegressionMetricsCalculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public final class DemandLstmTrainer {
    private static final int RANDOM_SEED = 437;
    private static final List<DemandLstmConfiguration> CANDIDATES = List.of(
            new DemandLstmConfiguration(32, 6, 128, 0.001),
            new DemandLstmConfiguration(64, 8, 128, 0.001));

    public TuningResult tune(DemandSequenceData data) {
        List<DemandLstmCandidateResult> candidates = new ArrayList<>();
        DemandLstmCandidateResult best = null;

        for (DemandLstmConfiguration configuration : CANDIDATES) {
            MultiLayerNetwork network = createNetwork(data.inputFeatureCount(), configuration);
            train(network, data.training(), configuration);
            RegressionMetrics metrics = evaluate(
                    network, data.evaluation(), data.scaling(), configuration.batchSize());
            DemandLstmCandidateResult candidate =
                    new DemandLstmCandidateResult(configuration, metrics);
            candidates.add(candidate);

            if (best == null || isBetter(candidate, best)) {
                best = candidate;
            }
        }
        return new TuningResult(best, List.copyOf(candidates));
    }

    public MultiLayerNetwork trainFinal(
            DemandSequenceData data,
            DemandLstmConfiguration configuration) {
        MultiLayerNetwork network = createNetwork(data.inputFeatureCount(), configuration);
        train(network, data.training(), configuration);
        return network;
    }

    public RegressionMetrics evaluate(
            MultiLayerNetwork network,
            DataSet evaluation,
            DemandScalingModel scaling,
            int batchSize) {
        RegressionMetricsCalculator calculator = new RegressionMetricsCalculator();
        DataSetIterator iterator = iterator(evaluation, batchSize, false, 0);
        int finalTimeStep = DemandSequenceBuilder.LOOKBACK_MONTHS - 1;

        while (iterator.hasNext()) {
            DataSet batch = iterator.next();
            INDArray output = network.output(batch.getFeatures(), false);
            int examples = (int) output.size(0);
            for (int index = 0; index < examples; index++) {
                double predictedScaled = output.getDouble(index, 0, finalTimeStep);
                double actualScaled = batch.getLabels().getDouble(index, 0, finalTimeStep);
                calculator.add(
                        scaling.unscaleDemand(actualScaled),
                        scaling.unscaleDemand(predictedScaled));
            }
        }
        return calculator.result();
    }

    private MultiLayerNetwork createNetwork(
            int inputFeatures,
            DemandLstmConfiguration configuration) {
        MultiLayerConfiguration networkConfiguration = new NeuralNetConfiguration.Builder()
                .seed(RANDOM_SEED)
                .weightInit(WeightInit.XAVIER)
                .updater(new Adam(configuration.learningRate()))
                .l2(0.0001)
                .list()
                .layer(new LSTM.Builder()
                        .nIn(inputFeatures)
                        .nOut(configuration.hiddenUnits())
                        .activation(Activation.TANH)
                        .build())
                .layer(new RnnOutputLayer.Builder(LossFunctions.LossFunction.MSE)
                        .nIn(configuration.hiddenUnits())
                        .nOut(1)
                        .activation(Activation.IDENTITY)
                        .build())
                .build();

        MultiLayerNetwork network = new MultiLayerNetwork(networkConfiguration);
        network.init();
        return network;
    }

    private void train(
            MultiLayerNetwork network,
            DataSet training,
            DemandLstmConfiguration configuration) {
        for (int epoch = 0; epoch < configuration.epochs(); epoch++) {
            DataSetIterator iterator = iterator(
                    training,
                    configuration.batchSize(),
                    true,
                    RANDOM_SEED + epoch);
            network.fit(iterator);
        }
    }

    private DataSetIterator iterator(
            DataSet data,
            int batchSize,
            boolean shuffle,
            int seed) {
        List<DataSet> examples = new ArrayList<>(data.asList());
        if (shuffle) {
            Collections.shuffle(examples, new Random(seed));
        }
        return new ListDataSetIterator<>(examples, batchSize);
    }

    private boolean isBetter(
            DemandLstmCandidateResult candidate,
            DemandLstmCandidateResult best) {
        Comparator<DemandLstmCandidateResult> comparator = Comparator
                .comparingDouble((DemandLstmCandidateResult result) ->
                        -result.validationMetrics().mae())
                .thenComparingDouble(result -> -result.validationMetrics().rmse())
                .thenComparingInt(result -> -result.configuration().hiddenUnits());
        return comparator.compare(candidate, best) > 0;
    }

    public record TuningResult(
            DemandLstmCandidateResult bestCandidate,
            List<DemandLstmCandidateResult> candidates) {
    }
}
