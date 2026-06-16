package zw.ac.msu.gmbdss.service;

import org.junit.jupiter.api.Test;

import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NextMonthPredictionServiceTest {
    @Test
    void predictsTheMonthAfterTwentyFiveValidatedDailyRecords() throws Exception {
        GmbDecisionSupportService models = new GmbDecisionSupportService();
        NextMonthPredictionRequest request = new DailyOperationsSampleService().loadSample();

        NextMonthPredictionResult result = new NextMonthPredictionService(models).predict(request);

        assertEquals(YearMonth.of(2025, 12), result.observationMonth());
        assertEquals(YearMonth.of(2026, 1), result.predictionMonth());
        assertTrue(Double.isFinite(result.demandForecast().forecastUnits()));
        assertTrue(result.hotspotPrediction().hotspotProbability() >= 0.0);
        assertTrue(result.efficiencyPrediction().predictedEfficiencyPercent() >= 0.0);
    }
}
