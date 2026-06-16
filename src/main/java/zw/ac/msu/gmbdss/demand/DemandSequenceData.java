package zw.ac.msu.gmbdss.demand;

import org.nd4j.linalg.dataset.DataSet;

public record DemandSequenceData(
        DataSet training,
        DataSet evaluation,
        DemandScalingModel scaling,
        int inputFeatureCount,
        int lookbackMonths,
        int trainingExamples,
        int evaluationExamples) {
}
