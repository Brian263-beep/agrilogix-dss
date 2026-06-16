package zw.ac.msu.gmbdss.baseline;

import java.util.List;
import java.util.Map;

public record ClassificationBaselineResult(
        String modelName,
        String target,
        String rule,
        int predictedClass,
        long trainingNormalCount,
        long trainingHotspotCount,
        Map<String, ClassificationMetrics> metricsBySplit,
        List<PredictionSample> samples) {

    public record PredictionSample(String split, int actual, int predicted) {
    }
}
