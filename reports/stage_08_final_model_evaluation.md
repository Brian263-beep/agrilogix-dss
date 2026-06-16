# Final Model Evaluation and Selection

This report is generated from the saved model-evaluation CSV files.

| Objective | Algorithm | Decision | Key evidence |
|---|---|---|---|
| Input Demand Forecasting | DL4J LSTM | SELECTED | Improved all four 2025 metrics over the seasonal historical-average baseline. |
| Storage Hotspot Identification | Weka Random Forest | PILOT_WITH_HUMAN_REVIEW | Beat the always-Normal baseline on recall, F1, balanced accuracy, and test ROC-AUC was 0.9614. |
| Distribution Efficiency Prediction | Weka Random Forest Regression | SELECTED | Improved all 2025 baseline metrics and changed R-squared from negative to positive 0.1868. |

## Input Demand Forecasting

- **Algorithm:** DL4J LSTM
- **Decision:** SELECTED
- **Model file:** `input_demand_lstm.zip`
- **Limitation:** The improvement is modest and CPU retraining takes about 23 minutes.
- **Recommendation:** Use for one-month-ahead forecasts while retaining the seasonal baseline as a monitoring benchmark.

| Metric | Baseline | Model | Result |
|---|---:|---:|---|
| MAE | 117.5182 | 111.2077 | Improved |
| RMSE | 231.7924 | 225.3705 | Improved |
| R_SQUARED | 0.9049 | 0.9101 | Improved |
| MAPE_PERCENT | 15.9800 | 15.2295 | Improved |

## Storage Hotspot Identification

- **Algorithm:** Weka Random Forest
- **Decision:** PILOT_WITH_HUMAN_REVIEW
- **Model file:** `storage_hotspot_random_forest.model`
- **Limitation:** Test recall is only 21.54%, meaning 51 of 65 hotspots were missed at the selected threshold.
- **Recommendation:** Use as a ranked risk alert with staff review, not as an autonomous hotspot decision. Investigate threshold calibration and additional leading indicators.

| Metric | Baseline | Model | Result |
|---|---:|---:|---|
| RECALL | 0.0000 | 0.2154 | Improved |
| F1 | 0.0000 | 0.3256 | Improved |
| BALANCED_ACCURACY | 0.5000 | 0.6029 | Improved |
| ACCURACY | 0.9179 | 0.9268 | Improved |

## Distribution Efficiency Prediction

- **Algorithm:** Weka Random Forest Regression
- **Decision:** SELECTED
- **Model file:** `distribution_efficiency_random_forest.model`
- **Limitation:** Most efficiency variation remains unexplained and the serialized forest is comparatively large.
- **Recommendation:** Use as a planning estimate with prediction monitoring; collect richer route, vehicle, driver, and disruption data.

| Metric | Baseline | Model | Result |
|---|---:|---:|---|
| MAE | 3.3419 | 2.9642 | Improved |
| RMSE | 4.2450 | 3.6916 | Improved |
| R_SQUARED | -0.0752 | 0.1868 | Improved |
| MAPE_PERCENT | 3.5369 | 3.1455 | Improved |

## Overall Decision

The demand and efficiency models are selected for DSS integration. The hotspot model should enter a supervised pilot because its ranking ability is strong, but its current threshold misses too many actual hotspots.
