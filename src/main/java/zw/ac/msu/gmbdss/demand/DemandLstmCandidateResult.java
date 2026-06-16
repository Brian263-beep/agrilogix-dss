package zw.ac.msu.gmbdss.demand;

import zw.ac.msu.gmbdss.baseline.RegressionMetrics;

public record DemandLstmCandidateResult(
        DemandLstmConfiguration configuration,
        RegressionMetrics validationMetrics) {
}
