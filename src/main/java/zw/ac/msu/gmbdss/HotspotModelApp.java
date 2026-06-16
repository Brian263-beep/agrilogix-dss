package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.hotspot.HotspotModelReport;
import zw.ac.msu.gmbdss.hotspot.HotspotModelService;
import zw.ac.msu.gmbdss.hotspot.HotspotTrainingResult;

import java.nio.file.Path;

public final class HotspotModelApp {
    private HotspotModelApp() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Stage 5 may take a few minutes while Random Forest candidates are trained.");
        Path modelPath = Path.of("models", "storage_hotspot_random_forest.model")
                .toAbsolutePath()
                .normalize();

        HotspotTrainingResult result = new HotspotModelService()
                .trainEvaluateAndSave(modelPath);

        HotspotModelReport report = new HotspotModelReport();
        report.print(result, System.out);
        report.save(result, Path.of("reports").toAbsolutePath().normalize());
    }
}
