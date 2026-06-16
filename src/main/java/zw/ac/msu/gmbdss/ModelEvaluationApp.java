package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.evaluation.ModelDecision;
import zw.ac.msu.gmbdss.evaluation.ModelEvaluationReport;
import zw.ac.msu.gmbdss.evaluation.ModelEvaluationService;

import java.nio.file.Path;
import java.util.List;

public final class ModelEvaluationApp {
    private ModelEvaluationApp() {
    }

    public static void main(String[] args) throws Exception {
        List<ModelDecision> decisions = new ModelEvaluationService().evaluateAll();
        ModelEvaluationReport report = new ModelEvaluationReport();
        report.print(decisions, System.out);

        Path reportDirectory = Path.of("reports").toAbsolutePath().normalize();
        report.save(decisions, reportDirectory);
        System.out.println("Stage 8 reports saved to: " + reportDirectory);
    }
}
