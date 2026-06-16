package zw.ac.msu.gmbdss.service;

import java.util.List;

public record NextMonthPredictionRequest(
        String depotId,
        String productId,
        List<DailyOperationalRecord> dailyRecords) {

    public NextMonthPredictionRequest {
        dailyRecords = dailyRecords == null ? List.of() : List.copyOf(dailyRecords);
    }
}
