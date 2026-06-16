package zw.ac.msu.gmbdss.service;

import java.time.LocalDate;

public record DailyOperationalRecord(
        LocalDate date,
        double demandUnits,
        double sellingPriceUsd,
        double rainfallMm,
        double averageTemperatureC,
        double availableStockUnits,
        double plannedDeliveryDays,
        double truckCapacityTonnes,
        double tripsPlanned,
        double fuelPriceUsdLitre) {
}
