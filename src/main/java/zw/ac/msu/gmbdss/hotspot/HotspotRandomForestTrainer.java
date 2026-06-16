package zw.ac.msu.gmbdss.hotspot;

import weka.classifiers.trees.RandomForest;
import weka.core.Instance;
import weka.core.Instances;
import zw.ac.msu.gmbdss.baseline.ClassificationMetricsCalculator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class HotspotRandomForestTrainer {
    private static final int RANDOM_SEED = 437;
    private static final int[] TREE_COUNTS = {100, 250};
    private static final int[] MAXIMUM_DEPTHS = {8, 16, 0};
    private static final double[] THRESHOLDS = {0.25, 0.35, 0.45, 0.50};

    public TuningResult tune(Instances training, Instances validation) throws Exception {
        List<HotspotCandidateResult> candidates = new ArrayList<>();
        RandomForest bestForest = null;
        HotspotCandidateResult bestCandidate = null;

        for (int trees : TREE_COUNTS) {
            for (int depth : MAXIMUM_DEPTHS) {
                RandomForest forest = train(training, trees, depth);
                List<BinaryScore> scores = score(forest, validation);
                double rocAuc = new RocAucCalculator().calculate(scores);

                for (double threshold : THRESHOLDS) {
                    HotspotModelConfiguration configuration =
                            new HotspotModelConfiguration(trees, depth, threshold);
                    HotspotEvaluation evaluation = evaluate(scores, threshold, rocAuc);
                    HotspotCandidateResult candidate =
                            new HotspotCandidateResult(configuration, evaluation);
                    candidates.add(candidate);

                    if (bestCandidate == null || isBetter(candidate, bestCandidate)) {
                        bestCandidate = candidate;
                        bestForest = forest;
                    }
                }
            }
        }

        return new TuningResult(bestCandidate, List.copyOf(candidates), bestForest);
    }

    public RandomForest train(Instances training, HotspotModelConfiguration configuration)
            throws Exception {
        return train(training, configuration.trees(), configuration.maximumDepth());
    }

    public HotspotEvaluation evaluate(
            RandomForest forest,
            Instances instances,
            double threshold) throws Exception {
        List<BinaryScore> scores = score(forest, instances);
        return evaluate(scores, threshold, new RocAucCalculator().calculate(scores));
    }

    private RandomForest train(Instances training, int trees, int depth) throws Exception {
        RandomForest forest = new RandomForest();
        forest.setSeed(RANDOM_SEED);
        forest.setNumIterations(trees);
        forest.setMaxDepth(depth);
        forest.setNumFeatures(0);
        forest.buildClassifier(training);
        return forest;
    }

    private List<BinaryScore> score(RandomForest forest, Instances instances) throws Exception {
        List<BinaryScore> scores = new ArrayList<>(instances.numInstances());
        for (int index = 0; index < instances.numInstances(); index++) {
            Instance instance = instances.instance(index);
            double[] distribution = forest.distributionForInstance(instance);
            scores.add(new BinaryScore((int) instance.classValue(), distribution[1]));
        }
        return scores;
    }

    private HotspotEvaluation evaluate(
            List<BinaryScore> scores,
            double threshold,
            double rocAuc) {
        ClassificationMetricsCalculator calculator = new ClassificationMetricsCalculator();
        for (BinaryScore score : scores) {
            int predicted = score.hotspotProbability() >= threshold ? 1 : 0;
            calculator.add(score.actual(), predicted);
        }
        return new HotspotEvaluation(calculator.result(), rocAuc, threshold);
    }

    private boolean isBetter(
            HotspotCandidateResult candidate,
            HotspotCandidateResult currentBest) {
        Comparator<HotspotCandidateResult> comparator = Comparator
                .comparingDouble((HotspotCandidateResult result) ->
                        result.validationEvaluation().metrics().f1Score())
                .thenComparingDouble(result ->
                        result.validationEvaluation().metrics().balancedAccuracy())
                .thenComparingDouble(result ->
                        result.validationEvaluation().metrics().recall())
                .thenComparingDouble(result ->
                        result.validationEvaluation().rocAuc())
                .thenComparingInt(result -> -result.configuration().trees());
        return comparator.compare(candidate, currentBest) > 0;
    }

    public record TuningResult(
            HotspotCandidateResult bestCandidate,
            List<HotspotCandidateResult> candidates,
            RandomForest bestValidationForest) {
    }
}
