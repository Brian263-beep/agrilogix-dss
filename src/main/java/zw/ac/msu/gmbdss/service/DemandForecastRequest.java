package zw.ac.msu.gmbdss.service;

import java.util.List;

public record DemandForecastRequest(
        String depotId,
        String productId,
        List<DemandHistoryPoint> history) {

    public DemandForecastRequest {
        history = history == null ? List.of() : List.copyOf(history);
    }
}
