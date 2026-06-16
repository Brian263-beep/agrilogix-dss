# Stage 4: Baseline Models

## Learning goal

Before developing Random Forest or neural-network models, we need simple reference
scores. These reference rules are called **baselines**.

A future machine-learning model is useful only if it performs better than a sensible
simple rule.

## Baselines used in this project

### 1. Demand forecasting baseline

For each depot, product, and calendar month, Java calculates the average demand in
the training years. It uses that historical average as the prediction.

Example:

```text
Average October maize-seed demand at Bindura during training = 1,200 units
Baseline prediction for October 2024 at Bindura = 1,200 units
```

### 2. Storage hotspot baseline

Java finds the class that appears most often in training data and predicts that
class for every validation and test row.

Because Normal records greatly outnumber Hotspots, this baseline predicts Normal.
It may have high accuracy while completely failing to identify hotspots.

### 3. Distribution efficiency baseline

For each depot, product, and calendar month, Java calculates the average training
efficiency and uses it as the prediction.

## Run Stage 4 in IntelliJ IDEA

1. Open the project in IntelliJ.
2. In the Project panel, open `src/main/java`.
3. Expand `zw.ac.msu.gmbdss`.
4. Open `BaselineApp.java`.
5. Click the green triangle beside `main`.
6. Select **Run 'BaselineApp.main()'**.
7. Read the validation and test scores in the Run window.

## Run from IntelliJ's Terminal

```powershell
mvn compile exec:java -Dexec.mainClass=zw.ac.msu.gmbdss.BaselineApp
```

Run all ordinary tests with:

```powershell
mvn test
```

## Why validation and test are separate

- **Validation 2024:** used later to compare algorithms and choose settings.
- **Test 2025:** kept for the final fair performance check.

The baseline learns only from records marked `train` from 2018 through 2023.

## Important discovery about the hotspot validation data

The 2024 validation period contains 792 Normal rows and no Hotspot rows. Therefore,
2024 can confirm how a classifier behaves on Normal cases, but it cannot measure
whether the classifier finds hotspots.

For hotspot model selection, a later stage will create an internal chronological
fold from the training period, using an earlier group of years for fitting and a
later training year containing both classes for validation. The 2025 test records
will remain untouched until final evaluation.

## Understanding regression metrics

Demand and efficiency predict numbers, so they use regression metrics.

### MAE: Mean Absolute Error

MAE is the average size of the prediction mistake.

```text
Actual demand = 1,000
Predicted demand = 900
Absolute error = 100
```

Lower MAE is better. Demand MAE is expressed in product units. Efficiency MAE is
expressed in percentage points.

### RMSE: Root Mean Squared Error

RMSE penalizes large mistakes more strongly than MAE. Lower is better.

### R-squared

R-squared measures how much variation the model explains.

- `1.0`: perfect predictions
- `0.0`: no improvement over predicting one overall average
- Below `0.0`: worse than the overall-average reference

### MAPE

MAPE expresses average error as a percentage of the actual value. Lower is better.

## Understanding classification metrics

The hotspot model predicts either `0` for Normal or `1` for Hotspot.

### Accuracy

The percentage of all predictions that were correct. Accuracy can be misleading
when one class is much more common.

### Precision

Of the rows predicted as hotspots, how many really were hotspots?

### Recall

Of all real hotspots, how many did the model find? Missing a storage hotspot makes
recall especially important for this project.

### F1-score

F1 balances precision and recall. Higher is better.

### Balanced accuracy

This gives equal importance to Normal and Hotspot records, even when their counts
are very different.

## Confusion matrix

- **TP:** correctly predicted Hotspot
- **TN:** correctly predicted Normal
- **FP:** predicted Hotspot, but it was Normal
- **FN:** predicted Normal, but it was a Hotspot

False negatives are dangerous because they represent storage hotspots the DSS
failed to warn users about.

## Java files and their jobs

- `HistoricalAverageBaseline.java`: historical average regression rule.
- `MajorityClassBaseline.java`: majority-class classification rule.
- `RegressionMetricsCalculator.java`: calculates MAE, RMSE, R-squared, and MAPE.
- `ClassificationMetricsCalculator.java`: calculates classification metrics.
- `BaselineEvaluationService.java`: trains only on training rows and evaluates later rows.
- `BaselineReport.java`: displays and saves the results.
- `BaselineApp.java`: starts Stage 4.

## Generated reports

```text
reports/stage_04_baseline_metrics.csv
reports/stage_04_baseline_prediction_samples.csv
```

## Your practical exercise

1. What is the purpose of a baseline?
2. Why does the hotspot baseline always predict Normal?
3. Why can high accuracy be misleading for the hotspot task?
4. What does hotspot recall of zero mean?
5. Which is more sensitive to large mistakes: MAE or RMSE?
6. What must future models do before we consider them improvements?

## Expected conclusion

Stage 4 establishes minimum performance scores. The next stage can train real
machine-learning algorithms and compare their validation scores against these
baselines before checking the final test data.

The simple baselines operate directly on training history. They do not need all 196
to 249 transformed Stage 3 columns. The real algorithms developed next will use the
Stage 3 preprocessing pipeline.
