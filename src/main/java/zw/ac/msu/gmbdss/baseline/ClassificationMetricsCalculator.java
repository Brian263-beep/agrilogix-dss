package zw.ac.msu.gmbdss.baseline;

public final class ClassificationMetricsCalculator {
    private long truePositive;
    private long trueNegative;
    private long falsePositive;
    private long falseNegative;

    public void add(int actual, int predicted) {
        if ((actual != 0 && actual != 1) || (predicted != 0 && predicted != 1)) {
            throw new IllegalArgumentException("Binary classification values must be 0 or 1.");
        }
        if (actual == 1 && predicted == 1) {
            truePositive++;
        } else if (actual == 0 && predicted == 0) {
            trueNegative++;
        } else if (actual == 0) {
            falsePositive++;
        } else {
            falseNegative++;
        }
    }

    public ClassificationMetrics result() {
        long observations = truePositive + trueNegative + falsePositive + falseNegative;
        if (observations == 0) {
            throw new IllegalStateException("No classification predictions were evaluated.");
        }

        double accuracy = ratio(truePositive + trueNegative, observations);
        double precision = ratio(truePositive, truePositive + falsePositive);
        double recall = ratio(truePositive, truePositive + falseNegative);
        double specificity = ratio(trueNegative, trueNegative + falsePositive);
        double f1 = precision + recall == 0.0
                ? 0.0
                : 2.0 * precision * recall / (precision + recall);

        return new ClassificationMetrics(
                observations,
                truePositive,
                trueNegative,
                falsePositive,
                falseNegative,
                accuracy,
                precision,
                recall,
                f1,
                specificity,
                (recall + specificity) / 2.0);
    }

    private double ratio(long numerator, long denominator) {
        return denominator == 0 ? 0.0 : (double) numerator / denominator;
    }
}
