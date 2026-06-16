# Stage 5: Random Forest Storage Hotspot Model

## Learning goal

Stage 5 develops the first real machine-learning model: a Weka Random Forest that
predicts whether a depot will become a storage hotspot.

The target is:

```text
storage_hotspot_label
```

- `0` means Normal.
- `1` means Hotspot.

## What is a Random Forest?

A decision tree asks a sequence of questions, such as:

```text
Is the month June or July?
Is warehouse capacity below a particular value?
Is the depot in a certain natural region?
```

One tree can make unstable decisions. A Random Forest trains many different trees
and combines their votes. This usually gives more reliable predictions.

## Why Stage 5 uses the storage model first

This task demonstrates classification, class imbalance, probability thresholds,
model tuning, confusion matrices, and model serialization. These are core topics in
the DSI437 Java module.

Demand forecasting and efficiency regression will follow in later stages.

## Chronological development process

The model never randomly mixes years.

### Step 1: Internal training

```text
2018-2022: fit preprocessing and train candidate forests
```

### Step 2: Internal validation

```text
2023: compare tree settings and probability thresholds
```

The year 2023 contains both Normal and Hotspot records, so recall and F1 can be
measured properly.

### Step 3: 2024 audit

After choosing the settings, Java retrains through 2023 and checks 2024. The year
2024 contains no hotspots, so it tests false alarms on Normal records only.

### Step 4: Final model and test

```text
2018-2024: train the final model
2025: perform the final untouched test
```

## Run Stage 5 in IntelliJ IDEA

1. Open the project in IntelliJ.
2. In the Project panel, open `src/main/java`.
3. Expand `zw.ac.msu.gmbdss`.
4. Open `HotspotModelApp.java`.
5. Click the green triangle beside `main`.
6. Select **Run 'HotspotModelApp.main()'**.
7. Wait while several Random Forest candidates are trained.
8. Read the selected settings and performance metrics in the Run window.

This stage can take longer than earlier stages because Java is now genuinely
training machine-learning models.

You may see an ARPACK warning followed by a message saying a `native_ref` library
loaded successfully. This means Weka used its compatible Windows fallback and is
not a model-training failure.

## Run from IntelliJ's Terminal

```powershell
mvn compile exec:java -Dexec.mainClass=zw.ac.msu.gmbdss.HotspotModelApp
```

Run the automated tests with:

```powershell
mvn test
```

## Class imbalance

Hotspots are much less common than Normal records. Without correction, a model can
learn to say Normal almost every time.

Stage 5 gives Hotspot training rows a larger weight:

```text
hotspot weight = number of Normal rows / number of Hotspot rows
```

This tells Weka that missing a rare hotspot is important.

The weight learned during internal training is kept fixed during later retraining.
Changing it after threshold selection would change the model's probability scale.

## Hyperparameter tuning

A hyperparameter is a setting chosen before the model learns.

Stage 5 compares:

- Number of trees: `100` and `250`
- Maximum depth: `8`, `16`, and unlimited
- Hotspot probability threshold: `0.25`, `0.35`, `0.45`, and `0.50`

This gives 24 candidate combinations. Java selects the highest 2023 F1-score,
using balanced accuracy and recall as tie-breakers.

## Probability threshold

Random Forest produces a probability, for example:

```text
Hotspot probability = 0.42
```

With threshold `0.50`, this is classified as Normal. With threshold `0.35`, it is
classified as Hotspot. A lower threshold usually finds more hotspots but can create
more false alarms.

## ROC-AUC

ROC-AUC measures how well the model ranks hotspots above normal records across all
possible thresholds.

- `1.0`: perfect ranking
- `0.5`: similar to random ranking
- Below `0.5`: poor ranking

ROC-AUC cannot be calculated for 2024 because that year contains only Normal rows.

## Saved model

The trained Weka model is saved as:

```text
models/storage_hotspot_random_forest.model
```

This file stores the trained forest and its Weka input header. Later, the DSS will
load this file instead of retraining every time it starts.

## Generated reports

```text
reports/stage_05_hotspot_tuning_results.csv
reports/stage_05_hotspot_final_metrics.csv
reports/stage_05_hotspot_model_metadata.csv
```

The tuning report shows all 24 candidates. The final metrics report contains 2023,
2024, and 2025 results. The metadata report records preprocessing and model settings.

## Java files and their jobs

- `HotspotDatasetBuilder.java`: changes Stage 3 arrays into Weka datasets.
- `HotspotRandomForestTrainer.java`: trains candidates and chooses the best one.
- `RocAucCalculator.java`: calculates ROC-AUC.
- `HotspotModelService.java`: controls tuning, retraining, testing, and saving.
- `HotspotModelReport.java`: explains and saves results.
- `HotspotModelApp.java`: starts Stage 5.

## Your practical exercise

1. Why do we validate on 2023 rather than 2024?
2. Why are hotspot rows given more weight?
3. What happens when the probability threshold is lowered?
4. Why should F1 and balanced accuracy be considered alongside accuracy?
5. What does a false negative mean in the GMB storage context?
6. Did Random Forest beat the Stage 4 baseline on hotspot recall and F1?

## Expected conclusion

Stage 5 produces a trained, serialized Java classification model. It is considered
better than the baseline only when it finds real hotspots while controlling false
alarms. Later stages will develop the regression and forecasting models.
