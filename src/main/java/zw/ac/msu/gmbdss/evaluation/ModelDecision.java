package zw.ac.msu.gmbdss.evaluation;

import java.nio.file.Path;
import java.util.List;

public record ModelDecision(
        String objective,
        String algorithm,
        String taskType,
        String status,
        Path modelPath,
        long modelSizeBytes,
        List<MetricComparison> comparisons,
        String evidence,
        String limitation,
        String recommendation) {

    public ModelDecision {
        comparisons = List.copyOf(comparisons);
    }

    public record MetricComparison(
            String metric,
            double baseline,
            double model,
            double absoluteChange,
            double relativeImprovementPercent,
            boolean improved) {
    }
}
