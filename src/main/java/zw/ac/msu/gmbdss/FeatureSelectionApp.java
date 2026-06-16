package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.features.FeatureCatalog;
import zw.ac.msu.gmbdss.features.FeaturePlanValidator;
import zw.ac.msu.gmbdss.features.FeatureSelectionReport;
import zw.ac.msu.gmbdss.features.ModelFeaturePlan;

import java.nio.file.Path;
import java.util.List;

public final class FeatureSelectionApp {
    private FeatureSelectionApp() {
    }

    public static void main(String[] args) throws Exception {
        List<ModelFeaturePlan> plans = FeatureCatalog.allPlans();
        FeaturePlanValidator validator = new FeaturePlanValidator();

        for (ModelFeaturePlan plan : plans) {
            validator.validate(plan);
        }

        FeatureSelectionReport report = new FeatureSelectionReport();
        report.print(plans, System.out);

        Path reportPath = Path.of("reports", "stage_02_feature_plan.csv")
                .toAbsolutePath()
                .normalize();
        report.saveCsv(plans, reportPath);
        System.out.println("Detailed feature plan saved to: " + reportPath);
    }
}
