package zw.ac.msu.gmbdss.baseline;

/**
 * Evaluation results for a model that predicts a continuous number.
 */
public record RegressionMetrics(
        long observations,
        double mae,
        double rmse,
        double rSquared,
        double mapePercent) {
}
