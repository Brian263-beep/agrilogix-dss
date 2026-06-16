package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.lagged.LaggedNextMonthTrainer;
import zw.ac.msu.gmbdss.lagged.LaggedTrainingSummary;

public final class LaggedNextMonthModelApp {
    private LaggedNextMonthModelApp() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("STAGE 12: LAGGED NEXT-MONTH STORAGE AND EFFICIENCY MODELS");
        LaggedTrainingSummary summary = new LaggedNextMonthTrainer().trainEvaluateAndSave();
        System.out.printf(
                "Storage hotspot: accuracy %.4f | recall %.4f | F1 %.4f | AUC %.4f%n",
                summary.hotspotMetrics().accuracy(),
                summary.hotspotMetrics().recall(),
                summary.hotspotMetrics().f1Score(),
                summary.hotspotRocAuc());
        System.out.printf(
                "Distribution efficiency: MAE %.4f | RMSE %.4f | R2 %.4f | MAPE %.2f%%%n",
                summary.efficiencyMetrics().mae(),
                summary.efficiencyMetrics().rmse(),
                summary.efficiencyMetrics().rSquared(),
                summary.efficiencyMetrics().mapePercent());
        System.out.println("Saved lagged models to the models folder.");
    }
}
