package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.demand.DemandLstmReport;
import zw.ac.msu.gmbdss.demand.DemandLstmService;
import zw.ac.msu.gmbdss.demand.DemandLstmTrainingResult;

import java.nio.file.Path;

public final class DemandLstmApp {
    private DemandLstmApp() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("Stage 6 trains two LSTM candidates. This may take several minutes on CPU.");
        Path modelPath = Path.of("models", "input_demand_lstm.zip")
                .toAbsolutePath()
                .normalize();

        DemandLstmTrainingResult result = new DemandLstmService()
                .trainEvaluateAndSave(modelPath);

        DemandLstmReport report = new DemandLstmReport();
        report.print(result, System.out);
        report.save(result, Path.of("reports").toAbsolutePath().normalize());
    }
}
