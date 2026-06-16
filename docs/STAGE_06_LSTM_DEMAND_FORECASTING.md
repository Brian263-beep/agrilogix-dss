# Stage 6: DL4J LSTM Demand Forecasting

## Learning goal

Stage 6 develops a deep-learning time-series model using Eclipse Deeplearning4j.
The model predicts agricultural-input demand one month ahead.

## What is an LSTM?

LSTM means **Long Short-Term Memory**. It is a type of recurrent neural network
designed to learn patterns across ordered sequences.

For this project, each sequence contains the previous 12 months. The LSTM can learn
patterns such as planting seasons, rainfall changes, price movement, and recurring
product demand.

## Forecasting question

The model answers:

> Given the previous 12 months, how many units will this depot-product combination
> demand next month?

This is a one-month-ahead rolling forecast. Actual demand from previous months is
allowed because it is known before the next month starts.

## Information at each historical month

1. Previous demand
2. Product selling price
3. Rainfall
4. Average temperature
5. Opening stock
6. Month represented as a sine value
7. Month represented as a cosine value

Sine and cosine help the neural network understand that December and January are
neighbours in a repeating yearly cycle.

## Chronological development process

### Model selection

```text
Training targets: 2019-2023
Validation targets: 2024
```

The first usable target is in 2019 because every example needs 12 earlier months.

### Final evaluation

```text
Final training targets: 2019-2024
Untouched test targets: 2025
```

## Run Stage 6 in IntelliJ IDEA

1. Open `src/main/java/zw/ac/msu/gmbdss`.
2. Open `DemandLstmApp.java`.
3. Click the green triangle beside `main`.
4. Select **Run 'DemandLstmApp.main()'**.
5. Wait while two neural-network candidates train on the CPU.
6. Read the selected architecture and forecast metrics in the Run window.

Training takes longer than previous stages because backpropagation repeatedly
adjusts thousands of neural-network weights. On the current 4 GB CPU setup, the
complete two-candidate tuning and final retraining run took about 23 minutes.

## Run from IntelliJ's Terminal

```powershell
mvn compile exec:java -Dexec.mainClass=zw.ac.msu.gmbdss.DemandLstmApp
```

## Candidate neural networks

Stage 6 compares two manageable architectures:

```text
Candidate 1: 32 LSTM units, 6 epochs
Candidate 2: 64 LSTM units, 8 epochs
```

Both use the Adam optimizer and a learning rate of `0.001`. Java selects the model
with the lowest 2024 MAE.

## Important terms

- **Hidden units:** memory cells inside the LSTM.
- **Epoch:** one complete training pass over all examples.
- **Batch:** a smaller group of examples processed together.
- **Learning rate:** controls the size of weight adjustments.
- **Backpropagation:** calculates how network weights should change to reduce error.

## Logarithmic demand scaling

Demand values range from small quantities to several thousand units. Java applies:

```text
log(1 + demand)
```

before standardization. This compresses extreme values and helps the neural network
learn. Predictions are converted back into original product units for reporting.

Scaling rules are learned only from the fitting years.

## Metrics

- MAE: average error in product units
- RMSE: gives extra penalty to large errors
- R-squared: variation explained by the model
- MAPE: average percentage error

The LSTM is compared with the Stage 4 seasonal historical-average baseline.

In the completed run, the selected LSTM improved the 2025 MAE from `117.518` to
`111.208`. This is a real but modest improvement, showing that the seasonal
historical-average baseline was already a strong competitor.

## Saved files

```text
models/input_demand_lstm.zip
reports/stage_06_lstm_tuning_results.csv
reports/stage_06_lstm_final_metrics.csv
reports/stage_06_lstm_model_metadata.csv
```

The ZIP file contains the trained DL4J network architecture, weights, and updater
state. Java reloads it after saving to verify that it is usable.

## Java files and their jobs

- `DemandSequenceBuilder.java`: creates 12-month sequences.
- `DemandScalingModel.java`: learns and reverses scaling.
- `DemandLstmTrainer.java`: creates, trains, and evaluates LSTMs.
- `DemandLstmService.java`: controls tuning, final training, testing, and saving.
- `DemandLstmReport.java`: explains and saves results.
- `DemandLstmApp.java`: starts Stage 6.

## Your practical exercise

1. Why is the first training target in 2019 rather than 2018?
2. Why is previous demand allowed as an input?
3. Why are month sine and cosine used?
4. What happens during an epoch?
5. Why are demand values log-transformed?
6. Did the selected LSTM beat the Stage 4 baseline MAE and RMSE?

## Expected conclusion

Stage 6 produces a serialized DL4J demand forecaster and compares it honestly with
a strong seasonal baseline. A complex network is accepted only if its unseen-data
performance justifies the additional complexity.
