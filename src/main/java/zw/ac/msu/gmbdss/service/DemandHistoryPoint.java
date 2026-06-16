package zw.ac.msu.gmbdss.service;

import java.time.LocalDate;

public record DemandHistoryPoint(
        LocalDate date,
        double demandUnits,
        double sellingPriceUsd,
        double rainfallMm,
        double averageTemperatureC,
        double openingStockUnits) {
}
