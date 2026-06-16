package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.efficiency.EfficiencyModelReport;
import zw.ac.msu.gmbdss.efficiency.EfficiencyModelService;
import zw.ac.msu.gmbdss.efficiency.EfficiencyTrainingResult;

import java.nio.file.Path;

public final class EfficiencyModelApp {
    private EfficiencyModelApp() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Stage 7 trains six Random Forest regression candidates.");
        Path modelPath = Path.of("models", "distribution_efficiency_random_forest.model")
                .toAbsolutePath()
                .normalize();

        EfficiencyTrainingResult result = new EfficiencyModelService()
                .trainEvaluateAndSave(modelPath);

        EfficiencyModelReport report = new EfficiencyModelReport();
        report.print(result, System.out);
        report.save(result, Path.of("reports").toAbsolutePath().normalize());
    }
}
