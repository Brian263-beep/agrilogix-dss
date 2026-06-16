# Stage 12: Lagged Next-Month Storage and Efficiency Models

## 1. Why this stage was needed

Stage 11 allowed staff to enter 25 daily records from a completed month. Demand forecasting was already a true next-month forecast because the LSTM was trained with a 12-month lookback window.

Storage and distribution efficiency still needed improvement because the earlier Random Forest models were trained mainly as same-month models. Stage 12 fixes that by training new lagged models:

```text
Current month inputs -> following month target
```

This better matches the practical question: based on the completed month, what should GMB expect next month?

## 2. How the lag works

For each depot or depot-product series, the DSS pairs one month with the next month.

```text
May operational values -> June hotspot label
May delivery-plan values -> June distribution efficiency
```

The 25-day GUI still validates daily records first. Then the system aggregates those 25 days into the completed month and sends the monthly summary to the lagged next-month models.

## 3. Saved model files

- `models/next_month_storage_hotspot_random_forest.model`
- `models/next_month_distribution_efficiency_random_forest.model`
- `reports/stage_12_lagged_next_month_metrics.csv`

If these lagged files exist, the 25-day workflow uses them automatically. If they are missing, the DSS falls back to the older provisional scenario method.

## 4. Stage 12 results

### Next-month storage hotspot model

- Accuracy: 91.41%
- Recall: 55.88%
- F1-score: 52.78%
- Balanced accuracy: 75.32%
- ROC-AUC: 95.80%

This is a major improvement over the provisional warning. It still requires human review because missing a real hotspot is operationally costly.

### Next-month distribution efficiency model

- MAE: 3.22 percentage points
- RMSE: 3.97 percentage points
- R-squared: 0.0620
- MAPE: 3.41%

The efficiency model is useful as a planning estimate, but the low R-squared means much of the variation still depends on factors not yet captured, such as disruptions, vehicle condition, driver availability, route condition, and local operational constraints.

## 5. Run Stage 12 in IntelliJ IDEA

1. Open `src/main/java/zw/ac/msu/gmbdss/LaggedNextMonthModelApp.java`.
2. Click the green triangle beside `main()`.
3. Select **Run 'LaggedNextMonthModelApp.main()'**.
4. Wait while Java trains and saves the two lagged Random Forest models.
5. Open `reports/stage_12_lagged_next_month_metrics.csv` to inspect the results.

## 6. What changed in the DSS

The `25-Day Next Month` tab now uses:

- LSTM for next-month demand.
- Lagged Random Forest for next-month storage hotspot risk.
- Lagged Random Forest for next-month distribution efficiency.

The Executive Overview now communicates these as next-month decision-support outputs rather than provisional same-month scenarios.

## 7. Remaining limitation

The hotspot model was validated on the latest earlier year containing real hotspot events, because 2024 had no hotspot events. This is academically honest: the model is useful, but the dataset still needs more real future hotspot cases for stronger validation.
