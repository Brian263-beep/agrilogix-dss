# GMB DSS Synthetic Dataset

This package contains a reproducible synthetic dataset for the research project:

> A Machine Learning-Based Decision Support System for Input Demand Forecasting,
> Storage Hotspot Identification, and Distribution Efficiency at the Grain
> Marketing Board of Zimbabwe.

## Contents

- `gmb_dss_synthetic_dataset.csv`: 76,032 monthly depot-product records and 55 fields.
- `gmb_storage_hotspots.csv`: 6,336 unique depot-month observations for hotspot classification.
- `gmb_depots_lookup.csv`: 66 depot reference records mapped to provinces, districts, analytical regions, and natural regions.
- `gmb_products_lookup.csv`: 12 agricultural inputs with units and reference prices.
- `gmb_data_dictionary.csv`: field definitions and model-target descriptions.
- `gmb_dataset_summary.json`: validation and distribution summary.

## Model targets

- Demand forecasting: `quantity_demanded_units`
- Storage hotspot classification: `storage_hotspot_label`
- Distribution efficiency prediction: `distribution_efficiency_pct`

## Time split

- Train: January 2018 to December 2023
- Validation: January 2024 to December 2024
- Test: January 2025 to December 2025

Use the time split instead of a random split to reduce future-data leakage.

## Important limitation

This is synthetic academic data, not confidential or official GMB data. Depot
coordinates, capacities, distances, demand, prices, weather, stocks, and logistics
metrics are plausible approximations. They should be replaced or calibrated with
verified GMB and Government of Zimbabwe records before operational deployment.

Prices are expressed in simulated nominal USD per stated product unit. This avoids
mixing ZWL, ZiG, and USD values across the study period. The generator includes annual price growth
and a fertilizer price shock around 2022, but values remain simulated.

## Reproduction

Run `python work/generate_gmb_dataset.py` from the project root. The fixed random
seed `20260610` recreates the same files.
