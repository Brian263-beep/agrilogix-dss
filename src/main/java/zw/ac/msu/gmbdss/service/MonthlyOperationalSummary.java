package zw.ac.msu.gmbdss.service;

import java.time.YearMonth;

public record MonthlyOperationalSummary(
        YearMonth observationMonth,
        double totalDemandUnits,
        double averageSellingPriceUsd,
        double totalRainfallMm,
        double averageTemperatureC,
        double openingStockUnits,
        double closingAvailableStockUnits,
        double averagePlannedDeliveryDays,
        double averageTruckCapacityTonnes,
        double totalTripsPlanned,
        double averageFuelPriceUsdLitre) {
}
