package zw.ac.msu.gmbdss.preprocessing;

import java.util.Set;

/**
 * Describes how each selected column must be prepared for machine learning.
 */
public final class FeatureSchema {
    private static final Set<String> NUMERIC_FEATURES = Set.of(
            "year", "latitude", "longitude", "distance_from_hub_km",
            "warehouse_capacity_tonnes", "unit_weight_kg", "unit_cost_usd",
            "unit_selling_price_usd", "opening_stock_units", "reorder_level_units",
            "planned_delivery_days", "truck_capacity_tonnes", "trips_planned",
            "fuel_price_usd_litre", "rainfall_mm", "average_temperature_c");

    private FeatureSchema() {
    }

    public static FeatureKind kindOf(String feature) {
        return NUMERIC_FEATURES.contains(feature)
                ? FeatureKind.NUMERIC
                : FeatureKind.CATEGORICAL;
    }
}
