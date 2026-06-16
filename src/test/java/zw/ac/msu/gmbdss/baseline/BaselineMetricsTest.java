package zw.ac.msu.gmbdss.baseline;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BaselineMetricsTest {
    @Test
    void calculatesRegressionMetrics() {
        RegressionMetricsCalculator calculator = new RegressionMetricsCalculator();
        calculator.add(10.0, 12.0);
        calculator.add(20.0, 18.0);

        RegressionMetrics metrics = calculator.result();
        assertEquals(2, metrics.observations());
        assertEquals(2.0, metrics.mae(), 0.000001);
        assertEquals(2.0, metrics.rmse(), 0.000001);
        assertEquals(0.84, metrics.rSquared(), 0.000001);
        assertEquals(15.0, metrics.mapePercent(), 0.000001);
    }

    @Test
    void calculatesClassificationMetrics() {
        ClassificationMetricsCalculator calculator = new ClassificationMetricsCalculator();
        calculator.add(1, 1);
        calculator.add(1, 0);
        calculator.add(0, 1);
        calculator.add(0, 0);

        ClassificationMetrics metrics = calculator.result();
        assertEquals(4, metrics.observations());
        assertEquals(1, metrics.truePositive());
        assertEquals(1, metrics.trueNegative());
        assertEquals(1, metrics.falsePositive());
        assertEquals(1, metrics.falseNegative());
        assertEquals(0.5, metrics.accuracy(), 0.000001);
        assertEquals(0.5, metrics.precision(), 0.000001);
        assertEquals(0.5, metrics.recall(), 0.000001);
        assertEquals(0.5, metrics.f1Score(), 0.000001);
        assertEquals(0.5, metrics.balancedAccuracy(), 0.000001);
    }
}
