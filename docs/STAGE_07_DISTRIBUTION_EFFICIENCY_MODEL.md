# Stage 7: Distribution Efficiency Random Forest Regression

## Learning goal

Stage 7 develops a Weka Random Forest regression model that predicts distribution
efficiency before operations are completed.

The target is:

```text
distribution_efficiency_pct
```

This is a continuous percentage rather than a class, so the task is regression.

## What is regression?

Classification predicts a category such as Normal or Hotspot. Regression predicts
a number, such as an efficiency score of `93.5%`.

Each tree in the Random Forest predicts an efficiency value. The forest combines
the trees' predictions to produce the final estimate.

## Safe input information

Stage 7 uses the leakage-safe Stage 2 feature plan and Stage 3 preprocessing. Inputs
include information known during advance planning:

- Depot, province, region, and distance from hub
- Product and package information
- Opening stock and reorder level
- Planned delivery days and planned trips
- Truck capacity and fuel price
- Rainfall, temperature, month, and cropping season

It excludes realised results such as:

- Actual delivery days
- Delivery delay
- Trips completed
- Actual transport cost
- Quantity issued

These excluded values help calculate the target and would reveal the answer.

## Chronological development process

```text
2018-2023: train candidate forests
2024: select the best settings
2018-2024: train the final forest
2025: final untouched test
```

## Run Stage 7 in IntelliJ IDEA

1. Open `src/main/java/zw/ac/msu/gmbdss`.
2. Open `EfficiencyModelApp.java`.
3. Click the green triangle beside `main`.
4. Select **Run 'EfficiencyModelApp.main()'**.
5. Wait while six candidate forests are trained.
6. Read the selected settings and metrics in the Run window.

On the current machine, the completed resource-aware run took about four minutes.

## Run from IntelliJ's Terminal

```powershell
mvn compile exec:java -Dexec.mainClass=zw.ac.msu.gmbdss.EfficiencyModelApp
```

Run tests with:

```powershell
mvn test
```

## Candidate settings

Stage 7 compares:

- Trees: `50` and `100`
- Maximum depth: `6`, `10`, and `14`

This creates six candidate forests. Java selects the lowest 2024 MAE. RMSE and
R-squared are used as tie-breakers.

These settings are deliberately bounded for the current 4 GB Java environment.
An earlier experiment with 250 unlimited-depth trees exhausted the available heap.
Resource-aware tuning is normal engineering: candidate models must fit the hardware
on which the project is developed and deployed.

## Metrics and interpretation

### MAE

The average prediction error in percentage points. If MAE is `2.5`, predictions
are wrong by about 2.5 percentage points on average.

### RMSE

Similar to MAE, but large mistakes receive a greater penalty.

### R-squared

Shows how much variation in efficiency the model explains.

- `1.0`: perfect prediction
- `0.0`: similar to predicting one overall average
- Below `0.0`: worse than the overall-average reference

### MAPE

The average prediction error expressed as a percentage of actual efficiency.

## Baseline comparison

The Stage 4 test baseline was:

```text
MAE:       3.342
RMSE:      4.245
R-squared: -0.0752
MAPE:      3.54%
```

The Random Forest should reduce MAE and RMSE and ideally produce positive R-squared.

The completed 2025 test produced:

```text
MAE:       2.964
RMSE:      3.692
R-squared: 0.1868
MAPE:      3.15%
```

This improves every Stage 4 baseline metric. The positive R-squared means the model
explains some variation in distribution efficiency, although substantial unexplained
variation remains.

## Saved model and reports

```text
models/distribution_efficiency_random_forest.model
reports/stage_07_efficiency_tuning_results.csv
reports/stage_07_efficiency_final_metrics.csv
reports/stage_07_efficiency_model_metadata.csv
```

The Weka model file contains the trained forest and its input header. Java reloads
the file after saving to confirm it is valid.

## Java files and their jobs

- `EfficiencyDatasetBuilder.java`: creates Weka regression data.
- `EfficiencyRandomForestTrainer.java`: trains and compares candidate forests.
- `EfficiencyModelService.java`: controls validation, final training, testing, and saving.
- `EfficiencyModelReport.java`: displays and saves the metrics.
- `EfficiencyModelApp.java`: starts Stage 7.

## Your practical exercise

1. Why is this a regression task rather than classification?
2. Why are actual delivery days and trips completed excluded?
3. What does an MAE of 2 percentage points mean?
4. Why is RMSE usually larger than MAE?
5. Which forest settings were selected on 2024?
6. Did the final Random Forest beat the Stage 4 efficiency baseline?

## Expected conclusion

Stage 7 completes the three core predictive objectives: demand forecasting,
storage-hotspot classification, and distribution-efficiency regression. The next
stage can compare all final models and prepare them for DSS integration.
