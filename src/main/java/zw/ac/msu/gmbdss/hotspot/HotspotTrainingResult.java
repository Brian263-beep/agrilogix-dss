package zw.ac.msu.gmbdss.hotspot;

import java.nio.file.Path;
import java.util.List;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingModel;

public record HotspotTrainingResult(
        HotspotModelConfiguration selectedConfiguration,
        List<HotspotCandidateResult> candidates,
        HotspotEvaluation internalValidation,
        HotspotEvaluation year2024Audit,
        HotspotEvaluation finalTest,
        double tuningHotspotWeight,
        double auditHotspotWeight,
        double finalHotspotWeight,
        int finalTrainingRows,
        int finalTestRows,
        int machineFeatureCount,
        PreprocessingModel finalPreprocessingModel,
        Path modelPath) {
}
