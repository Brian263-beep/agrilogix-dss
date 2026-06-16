package zw.ac.msu.gmbdss.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GmbDecisionSupportServiceTest {
    @Test
    void loadsSavedModelsAndProducesAllThreeDecisionSupportResults() throws Exception {
        Stage9DemoData demo = new Stage9DemoDataLoader().load();
        GmbDecisionSupportService service = new GmbDecisionSupportService();

        DemandForecastResult demand = service.forecastDemand(demo.demandRequest());
        HotspotPredictionResult hotspot = service.identifyStorageHotspot(demo.hotspotInputs());
        EfficiencyPredictionResult efficiency = service.predictDistributionEfficiency(
                demo.efficiencyInputs());

        assertEquals(LocalDate.of(2025, 1, 1), demand.forecastMonth());
        assertTrue(Double.isFinite(demand.forecastUnits()));
        assertTrue(demand.forecastUnits() >= 0.0);
        assertTrue(hotspot.hotspotProbability() >= 0.0);
        assertTrue(hotspot.hotspotProbability() <= 1.0);
        assertTrue(efficiency.predictedEfficiencyPercent() >= 0.0);
        assertTrue(efficiency.predictedEfficiencyPercent() <= 100.0);

        LinkedHashMap<String, String> incomplete = new LinkedHashMap<>(demo.hotspotInputs());
        incomplete.remove("depot_id");
        assertThrows(
                IllegalArgumentException.class,
                () -> service.identifyStorageHotspot(incomplete));
    }
}
