package zw.ac.msu.gmbdss.features;

import zw.ac.msu.gmbdss.config.ProjectPaths;

import java.util.List;

/**
 * Defines which columns each model is allowed to use before training begins.
 */
public final class FeatureCatalog {
    private FeatureCatalog() {
    }

    public static List<ModelFeaturePlan> allPlans() {
        return List.of(demandForecasting(), storageHotspot(), distributionEfficiency());
    }

    public static ModelFeaturePlan demandForecasting() {
        return new ModelFeaturePlan(
                "Input Demand Forecasting",
                "Predict how many units of an agricultural input will be requested.",
                ProjectPaths.mainDataset(),
                "quantity_demanded_units",
                List.of(
                        "year", "month", "quarter", "cropping_season",
                        "depot_id", "district", "province", "operational_region",
                        "natural_region", "latitude", "longitude", "depot_type",
                        "regional_hub", "distance_from_hub_km", "warehouse_capacity_tonnes",
                        "product_id", "product_category", "crop_or_use", "unit_of_measure",
                        "unit_weight_kg", "unit_cost_usd", "unit_selling_price_usd",
                        "opening_stock_units", "planned_delivery_days", "fuel_price_usd_litre",
                        "rainfall_mm", "average_temperature_c"),
                List.of(
                        exclude("record_id", "Identifier only; it describes a row but not demand."),
                        exclude("record_date", "Converted into year, month, and quarter instead."),
                        exclude("dataset_split", "Controls training/validation/testing; it is not a business feature."),
                        exclude("depot_name", "Human-readable duplicate of depot_id."),
                        exclude("product_name", "Human-readable duplicate of product_id."),
                        exclude("quantity_received_units", "A current-month supply response that may already reflect expected demand."),
                        exclude("quantity_issued_units", "Known after demand occurs and therefore leaks the current-month outcome."),
                        exclude("closing_stock_units", "Calculated after issues are made; unavailable before forecasting."),
                        exclude("backorder_units", "Calculated using current demand and therefore leaks the answer."),
                        exclude("reorder_level_units", "Generated from expected current demand in this synthetic dataset."),
                        exclude("stockout_days", "Observed after demand and stock availability interact."),
                        exclude("actual_delivery_days", "A realised result that is unknown at forecast time."),
                        exclude("delivery_delay_days", "A realised result that is unknown at forecast time."),
                        exclude("on_time_delivery", "A realised result that is unknown at forecast time."),
                        exclude("transport_mode", "Every row currently says Road truck, so it provides no variation."),
                        exclude("truck_capacity_tonnes", "Shipment information belongs to distribution planning, not demand."),
                        exclude("trips_planned", "Planned after supply requirements are known and can reveal expected demand."),
                        exclude("trips_completed", "A realised distribution result."),
                        exclude("transport_cost_usd", "A realised distribution result."),
                        exclude("demand_growth_index", "Synthetic hidden generator signal that would not be directly known operationally."),
                        exclude("distribution_efficiency_pct", "A different model's end-of-period target."),
                        exclude("input_inventory_tonnes", "Current depot result recorded after inventory movement."),
                        exclude("bulk_grain_inventory_tonnes", "Current depot result recorded after inventory movement."),
                        exclude("total_depot_inventory_tonnes", "Current depot result recorded after inventory movement."),
                        exclude("warehouse_utilization_pct", "Current storage result, not advance demand information."),
                        exclude("storage_status", "Current storage result."),
                        exclude("storage_hotspot_label", "A different model's target.")));
    }

    public static ModelFeaturePlan storageHotspot() {
        return new ModelFeaturePlan(
                "Storage Hotspot Identification",
                "Predict whether a depot is likely to reach critical storage pressure.",
                ProjectPaths.storageDataset(),
                "storage_hotspot_label",
                List.of(
                        "year", "month", "quarter", "depot_id", "district", "province",
                        "operational_region", "natural_region", "latitude", "longitude",
                        "depot_type", "regional_hub", "distance_from_hub_km",
                        "warehouse_capacity_tonnes", "rainfall_mm", "average_temperature_c"),
                List.of(
                        exclude("record_date", "Converted into year, month, and quarter instead."),
                        exclude("dataset_split", "Controls evaluation and must never help make predictions."),
                        exclude("depot_name", "Human-readable duplicate of depot_id."),
                        exclude("total_input_demand_units", "Same-month realised demand; later we can use a demand forecast instead."),
                        exclude("total_input_issued_units", "Same-month operational outcome."),
                        exclude("total_backorder_units", "Same-month operational outcome."),
                        exclude("average_stockout_days", "Same-month operational outcome."),
                        exclude("average_delivery_delay_days", "Same-month operational outcome."),
                        exclude("average_distribution_efficiency_pct", "Same-month result from another objective."),
                        exclude("input_inventory_tonnes", "Part of the calculation that creates warehouse utilization."),
                        exclude("bulk_grain_inventory_tonnes", "Part of the calculation that creates warehouse utilization."),
                        exclude("total_depot_inventory_tonnes", "Direct numerator used to calculate warehouse utilization."),
                        exclude("warehouse_utilization_pct", "The hotspot label is defined directly from this percentage."),
                        exclude("storage_status", "This already says Normal, Watch, or Hotspot and reveals the answer.")));
    }

    public static ModelFeaturePlan distributionEfficiency() {
        return new ModelFeaturePlan(
                "Distribution Efficiency Prediction",
                "Predict the expected efficiency of delivering inputs before operations finish.",
                ProjectPaths.mainDataset(),
                "distribution_efficiency_pct",
                List.of(
                        "year", "month", "quarter", "cropping_season",
                        "depot_id", "district", "province", "operational_region",
                        "natural_region", "latitude", "longitude", "depot_type",
                        "regional_hub", "distance_from_hub_km", "warehouse_capacity_tonnes",
                        "product_id", "product_category", "crop_or_use", "unit_of_measure",
                        "unit_weight_kg", "unit_cost_usd", "unit_selling_price_usd",
                        "opening_stock_units", "reorder_level_units", "planned_delivery_days",
                        "truck_capacity_tonnes", "trips_planned", "fuel_price_usd_litre",
                        "rainfall_mm", "average_temperature_c"),
                List.of(
                        exclude("record_id", "Identifier only; it has no operational meaning."),
                        exclude("record_date", "Converted into year, month, and quarter instead."),
                        exclude("dataset_split", "Controls evaluation and is not a prediction input."),
                        exclude("depot_name", "Human-readable duplicate of depot_id."),
                        exclude("product_name", "Human-readable duplicate of product_id."),
                        exclude("quantity_demanded_units", "Actual demand is unknown during advance planning; Model 1 will later supply a forecast."),
                        exclude("quantity_received_units", "A realised supply outcome."),
                        exclude("quantity_issued_units", "Used by the efficiency formula and would reveal part of the answer."),
                        exclude("closing_stock_units", "Known after operations finish."),
                        exclude("backorder_units", "Used by the fill-rate result and known after operations."),
                        exclude("stockout_days", "End-of-period operational outcome."),
                        exclude("actual_delivery_days", "Used to calculate delivery timeliness."),
                        exclude("delivery_delay_days", "Used directly in the efficiency calculation."),
                        exclude("on_time_delivery", "Direct statement of delivery performance."),
                        exclude("transport_mode", "Every current record has the same value, Road truck."),
                        exclude("trips_completed", "Used directly in the efficiency calculation."),
                        exclude("transport_cost_usd", "Used directly in the cost-efficiency calculation."),
                        exclude("demand_growth_index", "Synthetic hidden generator signal rather than an operational measurement."),
                        exclude("input_inventory_tonnes", "Same-month storage outcome."),
                        exclude("bulk_grain_inventory_tonnes", "Same-month storage outcome."),
                        exclude("total_depot_inventory_tonnes", "Same-month storage outcome."),
                        exclude("warehouse_utilization_pct", "Same-month storage outcome."),
                        exclude("storage_status", "Same-month storage outcome."),
                        exclude("storage_hotspot_label", "A different model's target.")));
    }

    private static ExcludedFeature exclude(String column, String reason) {
        return new ExcludedFeature(column, reason);
    }
}
