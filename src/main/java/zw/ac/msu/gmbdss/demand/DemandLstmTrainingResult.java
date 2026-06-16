package zw.ac.msu.gmbdss.demand;

import zw.ac.msu.gmbdss.baseline.RegressionMetrics;

import java.nio.file.Path;
import java.util.List;

public record DemandLstmTrainingResult(
        DemandLstmConfiguration selectedConfiguration,
        List<DemandLstmCandidateResult> candidates,
        RegressionMetrics validationMetrics,
        RegressionMetrics finalTestMetrics,
        int tuningTrainingExamples,
        int validationExamples,
        int finalTrainingExamples,
        int finalTestExamples,
        int inputFeatureCount,
        int lookbackMonths,
        DemandScalingModel finalScaling,
        Path modelPath) {
}
