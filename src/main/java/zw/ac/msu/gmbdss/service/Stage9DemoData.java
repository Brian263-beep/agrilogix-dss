package zw.ac.msu.gmbdss.service;

import java.util.Map;

public record Stage9DemoData(
        DemandForecastRequest demandRequest,
        double actualDemandUnits,
        Map<String, String> hotspotInputs,
        int actualHotspotLabel,
        Map<String, String> efficiencyInputs,
        double actualEfficiencyPercent) {

    public Stage9DemoData {
        hotspotInputs = Map.copyOf(hotspotInputs);
        efficiencyInputs = Map.copyOf(efficiencyInputs);
    }
}
