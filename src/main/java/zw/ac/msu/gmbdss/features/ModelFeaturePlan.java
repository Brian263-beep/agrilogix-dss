package zw.ac.msu.gmbdss.features;

import java.nio.file.Path;
import java.util.List;

/**
 * The agreed target, inputs, and exclusions for one machine-learning model.
 */
public record ModelFeaturePlan(
        String modelName,
        String purpose,
        Path dataset,
        String target,
        List<String> selectedFeatures,
        List<ExcludedFeature> excludedFeatures) {

    public ModelFeaturePlan {
        selectedFeatures = List.copyOf(selectedFeatures);
        excludedFeatures = List.copyOf(excludedFeatures);
    }
}
