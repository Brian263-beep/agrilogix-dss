package zw.ac.msu.gmbdss.efficiency;

import zw.ac.msu.gmbdss.baseline.RegressionMetrics;

public record EfficiencyCandidateResult(
        EfficiencyForestConfiguration configuration,
        RegressionMetrics validationMetrics) {
}
