package zw.ac.msu.gmbdss.preprocessing;

import java.util.List;
import java.util.Map;

public record PreprocessingResult(
        PreprocessingModel model,
        Map<String, Long> splitCounts,
        long missingInputValues,
        long unknownCategoryValues,
        double largestAbsoluteTrainingMean,
        List<TransformedRow> previewRows) {

    public record TransformedRow(String split, double target, double[] features) {
        public TransformedRow {
            features = features.clone();
        }

        @Override
        public double[] features() {
            return features.clone();
        }
    }
}
