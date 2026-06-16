package zw.ac.msu.gmbdss.baseline;

/**
 * Calculates regression metrics one prediction at a time.
 */
public final class RegressionMetricsCalculator {
    private long count;
    private double sumAbsoluteError;
    private double sumSquaredError;
    private double sumAbsolutePercentageError;
    private long percentageCount;
    private double actualMean;
    private double actualSumSquaredDifference;

    public void add(double actual, double predicted) {
        if (!Double.isFinite(actual) || !Double.isFinite(predicted)) {
            throw new IllegalArgumentException("Actual and predicted values must be finite numbers.");
        }

        double error = actual - predicted;
        count++;
        sumAbsoluteError += Math.abs(error);
        sumSquaredError += error * error;

        if (actual != 0.0) {
            sumAbsolutePercentageError += Math.abs(error / actual);
            percentageCount++;
        }

        double difference = actual - actualMean;
        actualMean += difference / count;
        double updatedDifference = actual - actualMean;
        actualSumSquaredDifference += difference * updatedDifference;
    }

    public RegressionMetrics result() {
        if (count == 0) {
            throw new IllegalStateException("No regression predictions were evaluated.");
        }
        double rSquared = actualSumSquaredDifference == 0.0
                ? 0.0
                : 1.0 - (sumSquaredError / actualSumSquaredDifference);
        double mape = percentageCount == 0
                ? Double.NaN
                : sumAbsolutePercentageError * 100.0 / percentageCount;

        return new RegressionMetrics(
                count,
                sumAbsoluteError / count,
                Math.sqrt(sumSquaredError / count),
                rSquared,
                mape);
    }
}
