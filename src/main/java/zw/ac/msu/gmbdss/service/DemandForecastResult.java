package zw.ac.msu.gmbdss.service;

import java.time.LocalDate;

public record DemandForecastResult(
        String depotId,
        String productId,
        LocalDate forecastMonth,
        double forecastUnits,
        String recommendation) {
}
