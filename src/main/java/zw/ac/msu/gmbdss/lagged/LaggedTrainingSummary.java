package zw.ac.msu.gmbdss.lagged;

import zw.ac.msu.gmbdss.baseline.ClassificationMetrics;
import zw.ac.msu.gmbdss.baseline.RegressionMetrics;

public record LaggedTrainingSummary(
        ClassificationMetrics hotspotMetrics,
        double hotspotRocAuc,
        double hotspotThreshold,
        int hotspotTrainingRows,
        int hotspotEvaluationRows,
        RegressionMetrics efficiencyMetrics,
        int efficiencyTrainingRows,
        int efficiencyEvaluationRows) {
}
