package zw.ac.msu.gmbdss.efficiency;

import weka.classifiers.trees.RandomForest;
import weka.core.Instances;
import zw.ac.msu.gmbdss.baseline.RegressionMetrics;
import zw.ac.msu.gmbdss.baseline.RegressionMetricsCalculator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class EfficiencyRandomForestTrainer {
    private static final int RANDOM_SEED = 437;
    private static final int[] TREE_COUNTS = {50, 100};
    private static final int[] MAXIMUM_DEPTHS = {6, 10, 14};

    public TuningResult tune(Instances training, Instances validation) throws Exception {
        List<EfficiencyCandidateResult> candidates = new ArrayList<>();
        EfficiencyCandidateResult best = null;

        for (int trees : TREE_COUNTS) {
            for (int depth : MAXIMUM_DEPTHS) {
                EfficiencyForestConfiguration configuration =
                        new EfficiencyForestConfiguration(trees, depth);
                long started = System.nanoTime();
                System.out.printf("Training candidate: %d trees, depth %d...%n", trees, depth);
                RandomForest forest = train(training, configuration);
                RegressionMetrics metrics = evaluate(forest, validation);
                EfficiencyCandidateResult candidate =
                        new EfficiencyCandidateResult(configuration, metrics);
                candidates.add(candidate);

                if (best == null || isBetter(candidate, best)) {
                    best = candidate;
                }
                double seconds = (System.nanoTime() - started) / 1_000_000_000.0;
                System.out.printf("  Completed in %.1f seconds: validation MAE %.4f%n",
                        seconds, metrics.mae());
                forest = null;
                System.gc();
            }
        }
        return new TuningResult(best, List.copyOf(candidates));
    }

    public RandomForest train(
            Instances training,
            EfficiencyForestConfiguration configuration) throws Exception {
        RandomForest forest = new RandomForest();
        forest.setSeed(RANDOM_SEED);
        forest.setNumIterations(configuration.trees());
        forest.setMaxDepth(configuration.maximumDepth());
        forest.setNumFeatures(0);
        forest.buildClassifier(training);
        return forest;
    }

    public RegressionMetrics evaluate(RandomForest forest, Instances evaluation)
            throws Exception {
        RegressionMetricsCalculator calculator = new RegressionMetricsCalculator();
        for (int index = 0; index < evaluation.numInstances(); index++) {
            double actual = evaluation.instance(index).classValue();
            double predicted = forest.classifyInstance(evaluation.instance(index));
            calculator.add(actual, predicted);
        }
        return calculator.result();
    }

    private boolean isBetter(
            EfficiencyCandidateResult candidate,
            EfficiencyCandidateResult currentBest) {
        Comparator<EfficiencyCandidateResult> comparator = Comparator
                .comparingDouble((EfficiencyCandidateResult result) ->
                        -result.validationMetrics().mae())
                .thenComparingDouble(result -> -result.validationMetrics().rmse())
                .thenComparingDouble(result -> result.validationMetrics().rSquared())
                .thenComparingInt(result -> -result.configuration().trees());
        return comparator.compare(candidate, currentBest) > 0;
    }

    public record TuningResult(
            EfficiencyCandidateResult bestCandidate,
            List<EfficiencyCandidateResult> candidates) {
    }
}
