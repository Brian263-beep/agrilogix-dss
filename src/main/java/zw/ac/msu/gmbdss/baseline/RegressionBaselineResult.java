package zw.ac.msu.gmbdss.baseline;

import java.util.List;
import java.util.Map;

public record RegressionBaselineResult(
        String modelName,
        String target,
        String rule,
        int learnedGroups,
        Map<String, RegressionMetrics> metricsBySplit,
        List<PredictionSample> samples) {

    public record PredictionSample(String split, double actual, double predicted) {
    }
}
