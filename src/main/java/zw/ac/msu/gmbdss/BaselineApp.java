package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.baseline.BaselineEvaluationService;
import zw.ac.msu.gmbdss.baseline.BaselineReport;
import zw.ac.msu.gmbdss.baseline.ClassificationBaselineResult;
import zw.ac.msu.gmbdss.baseline.RegressionBaselineResult;

import java.nio.file.Path;
import java.util.List;

public final class BaselineApp {
    private BaselineApp() {
    }

    public static void main(String[] args) throws Exception {
        BaselineEvaluationService evaluation = new BaselineEvaluationService();

        System.out.println("Learning demand baseline from training rows...");
        RegressionBaselineResult demand = evaluation.evaluateDemand();

        System.out.println("Learning hotspot baseline from training rows...");
        ClassificationBaselineResult hotspot = evaluation.evaluateStorageHotspot();

        System.out.println("Learning efficiency baseline from training rows...");
        RegressionBaselineResult efficiency = evaluation.evaluateDistributionEfficiency();

        List<RegressionBaselineResult> regressionResults = List.of(demand, efficiency);
        BaselineReport report = new BaselineReport();
        report.print(regressionResults, hotspot, System.out);

        Path reportDirectory = Path.of("reports").toAbsolutePath().normalize();
        report.save(regressionResults, hotspot, reportDirectory);
        System.out.println("Stage 4 reports saved to: " + reportDirectory);
    }
}
