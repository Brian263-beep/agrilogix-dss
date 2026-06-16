package zw.ac.msu.gmbdss;

import zw.ac.msu.gmbdss.service.DemandForecastResult;
import zw.ac.msu.gmbdss.service.EfficiencyPredictionResult;
import zw.ac.msu.gmbdss.service.GmbDecisionSupportService;
import zw.ac.msu.gmbdss.service.HotspotPredictionResult;
import zw.ac.msu.gmbdss.service.Stage9DemoData;
import zw.ac.msu.gmbdss.service.Stage9DemoDataLoader;
import zw.ac.msu.gmbdss.service.Stage9PredictionReport;

import java.nio.file.Path;

public final class DecisionSupportApp {
    private DecisionSupportApp() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("============================================================");
        System.out.println("STAGE 9: JAVA DECISION SUPPORT SERVICE");
        System.out.println("============================================================");
        System.out.println("Loading the three saved models and their preprocessing rules...");

        Stage9DemoData demo = new Stage9DemoDataLoader().load();
        GmbDecisionSupportService service = new GmbDecisionSupportService();

        DemandForecastResult demand = service.forecastDemand(demo.demandRequest());
        HotspotPredictionResult hotspot = service.identifyStorageHotspot(demo.hotspotInputs());
        EfficiencyPredictionResult efficiency = service.predictDistributionEfficiency(
                demo.efficiencyInputs());

        System.out.println();
        System.out.println("1. INPUT DEMAND FORECAST");
        System.out.printf("Depot / product: %s / %s%n", demand.depotId(), demand.productId());
        System.out.printf("Forecast month:  %s%n", demand.forecastMonth());
        System.out.printf("Forecast demand: %,.0f units%n", demand.forecastUnits());
        System.out.printf("Test reference:  %,.0f actual units%n", demo.actualDemandUnits());
        System.out.println("Decision:        " + demand.recommendation());

        System.out.println();
        System.out.println("2. STORAGE HOTSPOT RISK");
        System.out.printf("Depot:           %s%n", hotspot.depotId());
        System.out.printf("Risk probability: %.2f%%%n", hotspot.hotspotProbability() * 100.0);
        System.out.printf("Risk level:       %s%n", hotspot.riskLevel());
        System.out.printf("Human review:     %s%n", hotspot.humanReviewRequired() ? "Required" : "Not triggered");
        System.out.printf("Test reference:   %s%n", demo.actualHotspotLabel() == 1 ? "Actual Hotspot" : "Actual Normal");
        System.out.println("Decision:         " + hotspot.recommendation());

        System.out.println();
        System.out.println("3. DISTRIBUTION EFFICIENCY");
        System.out.printf("Depot / product:  %s / %s%n", efficiency.depotId(), efficiency.productId());
        System.out.printf("Predicted result: %.2f%%%n", efficiency.predictedEfficiencyPercent());
        System.out.printf("Performance band: %s%n", efficiency.performanceBand());
        System.out.printf("Test reference:   %.2f%% actual%n", demo.actualEfficiencyPercent());
        System.out.println("Decision:         " + efficiency.recommendation());

        Path report = Path.of("reports", "stage_09_prediction_demo.csv")
                .toAbsolutePath().normalize();
        new Stage9PredictionReport().save(demo, demand, hotspot, efficiency, report);

        System.out.println();
        System.out.println("STAGE 9 COMPLETE");
        System.out.println("The trained models can now be called through one Java service.");
        System.out.println("Demo report saved to: " + report);
    }
}
