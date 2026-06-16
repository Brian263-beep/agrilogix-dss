package zw.ac.msu.gmbdss.service;

import java.time.YearMonth;

public record NextMonthPredictionResult(
        YearMonth observationMonth,
        YearMonth predictionMonth,
        MonthlyOperationalSummary summary,
        DemandForecastResult demandForecast,
        HotspotPredictionResult hotspotPrediction,
        EfficiencyPredictionResult efficiencyPrediction,
        String methodologicalWarning) {
}
