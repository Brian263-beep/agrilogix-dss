package zw.ac.msu.gmbdss.gui;

import zw.ac.msu.gmbdss.features.ModelFeaturePlan;
import zw.ac.msu.gmbdss.preprocessing.FeatureKind;
import zw.ac.msu.gmbdss.preprocessing.FeatureSchema;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class GuiInputParser {
    private GuiInputParser() {
    }

    public static Map<String, Object> parse(
            ModelFeaturePlan plan,
            Map<String, String> rawValues) {
        Map<String, Object> parsed = new LinkedHashMap<>();
        for (String feature : plan.selectedFeatures()) {
            String raw = rawValues.get(feature);
            if (raw == null || raw.isBlank()) {
                throw new IllegalArgumentException(label(feature) + " is required.");
            }
            validateText(feature, raw.trim());
            if (FeatureSchema.kindOf(feature) == FeatureKind.NUMERIC) {
                try {
                    double value = Double.parseDouble(raw.trim());
                    if (!Double.isFinite(value)) {
                        throw new NumberFormatException("not finite");
                    }
                    validateRange(feature, value);
                    parsed.put(feature, value);
                } catch (NumberFormatException exception) {
                    throw new IllegalArgumentException(
                            label(feature) + " must be a valid number.", exception);
                }
            } else {
                parsed.put(feature, raw.trim());
            }
        }
        validateCalendar(rawValues);
        return parsed;
    }

    private static void validateText(String feature, String value) {
        if ("depot_id".equals(feature) && !value.matches("DPT-\\d{3}")) {
            throw new IllegalArgumentException("Depot ID must use the format DPT-001.");
        }
        if ("product_id".equals(feature) && !value.matches("[A-Z0-9]+-[A-Z0-9]+")) {
            throw new IllegalArgumentException("Product ID must use a code such as FERT-AN50.");
        }
        if ("month".equals(feature)) {
            int month = integer(value, "Month");
            if (month < 1 || month > 12) {
                throw new IllegalArgumentException("Month must be between 1 and 12.");
            }
        }
        if ("quarter".equals(feature) && !Set.of("Q1", "Q2", "Q3", "Q4").contains(value)) {
            throw new IllegalArgumentException("Quarter must be Q1, Q2, Q3, or Q4.");
        }
        if ("cropping_season".equals(feature)
                && !Set.of(
                "Summer production", "Winter production / harvest", "Land preparation")
                .contains(value)) {
            throw new IllegalArgumentException("Cropping Season is not recognised.");
        }
    }

    private static void validateRange(String feature, double value) {
        switch (feature) {
            case "year" -> range(value, 2010, 2100, "Year");
            case "latitude" -> range(value, -23.0, -15.0, "Latitude");
            case "longitude" -> range(value, 25.0, 34.0, "Longitude");
            case "average_temperature_c" -> range(value, -10.0, 55.0, "Average Temperature C");
            case "rainfall_mm" -> range(value, 0.0, 2_000.0, "Rainfall mm");
            case "fuel_price_usd_litre" -> range(value, 0.01, 20.0, "Fuel Price USD Litre");
            case "truck_capacity_tonnes" -> range(value, 0.1, 200.0, "Truck Capacity Tonnes");
            case "planned_delivery_days" -> range(value, 0.0, 90.0, "Planned Delivery Days");
            case "unit_weight_kg" -> range(value, 0.01, 10_000.0, "Unit Weight kg");
            case "unit_cost_usd", "unit_selling_price_usd" ->
                    range(value, 0.01, 100_000.0, label(feature));
            case "distance_from_hub_km", "warehouse_capacity_tonnes",
                    "opening_stock_units", "reorder_level_units", "trips_planned" ->
                    range(value, 0.0, 10_000_000.0, label(feature));
            default -> {
                // Other numeric fields use the finite-number check above.
            }
        }
    }

    private static void validateCalendar(Map<String, String> rawValues) {
        String monthText = rawValues.get("month");
        String quarter = rawValues.get("quarter");
        if (monthText == null || quarter == null || monthText.isBlank() || quarter.isBlank()) {
            return;
        }
        int month = integer(monthText.trim(), "Month");
        String expected = "Q" + ((month - 1) / 3 + 1);
        if (!expected.equals(quarter.trim())) {
            throw new IllegalArgumentException(
                    "Quarter " + quarter.trim() + " does not match month " + month
                            + "; expected " + expected + ".");
        }
    }

    private static int integer(String value, String name) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(name + " must be a whole number.", exception);
        }
    }

    private static void range(double value, double minimum, double maximum, String name) {
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException(
                    name + " must be between " + minimum + " and " + maximum + ".");
        }
    }

    public static String label(String feature) {
        String[] words = feature.split("_");
        StringBuilder label = new StringBuilder();
        for (String word : words) {
            if (!label.isEmpty()) {
                label.append(' ');
            }
            if (word.equals("usd")) {
                label.append("USD");
            } else if (word.equals("id")) {
                label.append("ID");
            } else if (word.equals("km")) {
                label.append("km");
            } else if (word.equals("kg")) {
                label.append("kg");
            } else if (word.equals("mm")) {
                label.append("mm");
            } else if (word.equals("c")) {
                label.append("C");
            } else {
                label.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return label.toString();
    }
}
