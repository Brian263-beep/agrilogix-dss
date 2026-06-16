package zw.ac.msu.gmbdss.gui;

import org.junit.jupiter.api.Test;
import zw.ac.msu.gmbdss.features.FeatureCatalog;
import zw.ac.msu.gmbdss.features.ModelFeaturePlan;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiInputParserTest {
    @Test
    void convertsNumericFieldsAndPreservesCategoricalFields() {
        ModelFeaturePlan plan = FeatureCatalog.storageHotspot();
        Map<String, String> raw = validHotspotValues(plan);

        Map<String, Object> parsed = GuiInputParser.parse(plan, raw);

        assertEquals(2026.0, parsed.get("year"));
        assertEquals("DPT-001", parsed.get("depot_id"));
        assertTrue(parsed.get("rainfall_mm") instanceof Double);
    }

    @Test
    void explainsMissingAndInvalidValuesInPlainLanguage() {
        ModelFeaturePlan plan = FeatureCatalog.storageHotspot();
        Map<String, String> missing = validHotspotValues(plan);
        missing.put("depot_id", "");
        IllegalArgumentException missingError = assertThrows(
                IllegalArgumentException.class,
                () -> GuiInputParser.parse(plan, missing));
        assertTrue(missingError.getMessage().contains("Depot ID is required"));

        Map<String, String> invalid = validHotspotValues(plan);
        invalid.put("rainfall_mm", "heavy");
        IllegalArgumentException numberError = assertThrows(
                IllegalArgumentException.class,
                () -> GuiInputParser.parse(plan, invalid));
        assertTrue(numberError.getMessage().contains("Rainfall mm must be a valid number"));
    }

    private Map<String, String> validHotspotValues(ModelFeaturePlan plan) {
        Map<String, String> values = new LinkedHashMap<>();
        for (String feature : plan.selectedFeatures()) {
            values.put(feature, switch (feature) {
                case "year" -> "2026";
                case "month" -> "6";
                case "quarter" -> "Q2";
                case "latitude" -> "-17.8";
                case "longitude" -> "31.0";
                case "distance_from_hub_km" -> "12";
                case "warehouse_capacity_tonnes" -> "15000";
                case "rainfall_mm" -> "35.5";
                case "average_temperature_c" -> "23.0";
                case "depot_id" -> "DPT-001";
                default -> "Example";
            });
        }
        return values;
    }
}
