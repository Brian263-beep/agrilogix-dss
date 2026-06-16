package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.features.FeatureCatalog;
import zw.ac.msu.gmbdss.features.FeaturePlanValidator;
import zw.ac.msu.gmbdss.features.ModelFeaturePlan;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingPipeline;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingReport;
import zw.ac.msu.gmbdss.preprocessing.PreprocessingResult;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class PreprocessingApp {
    private PreprocessingApp() {
    }

    public static void main(String[] args) throws Exception {
        FeaturePlanValidator planValidator = new FeaturePlanValidator();
        PreprocessingPipeline pipeline = new PreprocessingPipeline();
        List<PreprocessingResult> results = new ArrayList<>();

        for (ModelFeaturePlan plan : FeatureCatalog.allPlans()) {
            System.out.println("Preparing: " + plan.modelName());
            planValidator.validate(plan);
            results.add(pipeline.fitAndTransform(plan));
        }

        PreprocessingReport report = new PreprocessingReport();
        report.print(results, System.out);

        Path reportDirectory = Path.of("reports").toAbsolutePath().normalize();
        report.save(results, reportDirectory);
        System.out.println("Stage 3 audit files saved to: " + reportDirectory);
    }
}
