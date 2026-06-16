package zw.ac.msu.gmbdss.baseline;

/**
 * Evaluation results for binary classification, where class 1 is the hotspot.
 */
public record ClassificationMetrics(
        long observations,
        long truePositive,
        long trueNegative,
        long falsePositive,
        long falseNegative,
        double accuracy,
        double precision,
        double recall,
        double f1Score,
        double specificity,
        double balancedAccuracy) {
}
