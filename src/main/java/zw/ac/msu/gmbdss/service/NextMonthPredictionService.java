package zw.ac.msu.gmbdss.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import zw.ac.msu.gmbdss.lagged.LaggedNextMonthPredictor;

/**
 * Converts 25 daily records into the monthly inputs expected by the saved models.
 */
public final class NextMonthPredictionService {
    private final DailyOperationsAggregator aggregator = new DailyOperationsAggregator();
    private final MonthlyDemandHistoryService historyService = new MonthlyDemandHistoryService();
    private final OperationalProfileService profileService = new OperationalProfileService();
    private final GmbDecisionSupportService decisionSupportService;
    private final LaggedNextMonthPredictor laggedPredictor;

    public NextMonthPredictionService(GmbDecisionSupportService decisionSupportService) {
        this.decisionSupportService = decisionSupportService;
        this.laggedPredictor = loadLaggedPredictor();
    }

    public NextMonthPredictionResult predict(NextMonthPredictionRequest request) throws Exception {
        requireText(request == null ? null : request.depotId(), "Depot ID");
        requireText(request.productId(), "Product ID");
        MonthlyOperationalSummary summary = aggregator.aggregate(request.dailyRecords());
        LocalDate observationMonth = summary.observationMonth().atDay(1);
        YearMonth predictionMonth = summary.observationMonth().plusMonths(1);

        List<DemandHistoryPoint> demandHistory = new ArrayList<>(
                historyService.loadMonthsBefore(
                        request.depotId(), request.productId(), observationMonth, 11));
        demandHistory.add(new DemandHistoryPoint(
                observationMonth,
                summary.totalDemandUnits(),
                summary.averageSellingPriceUsd(),
                summary.totalRainfallMm(),
                summary.averageTemperatureC(),
                summary.openingStockUnits()));
        DemandForecastResult demand = decisionSupportService.forecastDemand(
                new DemandForecastRequest(request.depotId(), request.productId(), demandHistory));

        OperationalProfileService.OperationalProfiles profiles = profileService.load(
                request.depotId(), request.productId(), observationMonth);
        Map<String, Object> hotspotInputs = new LinkedHashMap<>(profiles.hotspotInputs());
        applyCalendar(hotspotInputs, laggedPredictor == null ? predictionMonth : summary.observationMonth());
        hotspotInputs.put("rainfall_mm", summary.totalRainfallMm());
        hotspotInputs.put("average_temperature_c", summary.averageTemperatureC());
        HotspotPredictionResult hotspot = laggedPredictor == null
                ? decisionSupportService.identifyStorageHotspot(hotspotInputs)
                : laggedPredictor.predictHotspot(hotspotInputs);

        Map<String, Object> efficiencyInputs = new LinkedHashMap<>(profiles.efficiencyInputs());
        applyCalendar(efficiencyInputs, laggedPredictor == null ? predictionMonth : summary.observationMonth());
        efficiencyInputs.put("cropping_season", croppingSeason(
                (laggedPredictor == null ? predictionMonth : summary.observationMonth()).getMonthValue()));
        efficiencyInputs.put("unit_selling_price_usd", summary.averageSellingPriceUsd());
        efficiencyInputs.put("opening_stock_units", summary.closingAvailableStockUnits());
        efficiencyInputs.put("planned_delivery_days", summary.averagePlannedDeliveryDays());
        efficiencyInputs.put("truck_capacity_tonnes", summary.averageTruckCapacityTonnes());
        efficiencyInputs.put("trips_planned", summary.totalTripsPlanned());
        efficiencyInputs.put("fuel_price_usd_litre", summary.averageFuelPriceUsdLitre());
        efficiencyInputs.put("rainfall_mm", summary.totalRainfallMm());
        efficiencyInputs.put("average_temperature_c", summary.averageTemperatureC());
        EfficiencyPredictionResult efficiency = laggedPredictor == null
                ? decisionSupportService.predictDistributionEfficiency(efficiencyInputs)
                : laggedPredictor.predictEfficiency(efficiencyInputs);

        return new NextMonthPredictionResult(
                summary.observationMonth(),
                predictionMonth,
                summary,
                demand,
                hotspot,
                efficiency,
                laggedPredictor == null
                        ? "Demand is a validated one-month-ahead LSTM forecast. Storage and efficiency are provisional "
                        + "scenario projections because lagged Random Forest files were not found."
                        : "Demand, storage, and efficiency now use next-month targets. The storage lagged model is still "
                        + "a staff-reviewed risk alert because missed hotspots remain operationally costly.");
    }

    private LaggedNextMonthPredictor loadLaggedPredictor() {
        if (!LaggedNextMonthPredictor.savedModelsAvailable()) {
            return null;
        }
        try {
            return new LaggedNextMonthPredictor();
        } catch (Exception exception) {
            return null;
        }
    }

    private void applyCalendar(Map<String, Object> values, YearMonth month) {
        values.put("year", month.getYear());
        values.put("month", month.getMonthValue());
        values.put("quarter", "Q" + ((month.getMonthValue() - 1) / 3 + 1));
    }

    private String croppingSeason(int month) {
        if (month >= 11 || month <= 4) {
            return "Summer production";
        }
        if (month <= 8) {
            return "Winter production / harvest";
        }
        return "Land preparation";
    }

    private void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required.");
        }
    }
}
