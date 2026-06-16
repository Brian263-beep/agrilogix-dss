package zw.ac.msu.gmbdss.efficiency;

import zw.ac.msu.gmbdss.baseline.RegressionMetrics;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingModel;

import java.nio.file.Path;
import java.util.List;

public record EfficiencyTrainingResult(
        EfficiencyForestConfiguration selectedConfiguration,
        List<EfficiencyCandidateResult> candidates,
        RegressionMetrics validationMetrics,
        RegressionMetrics finalTestMetrics,
        int validationTrainingRows,
        int validationRows,
        int finalTrainingRows,
        int finalTestRows,
        int machineFeatureCount,
        PreprocessingModel finalPreprocessingModel,
        Path modelPath) {
}
