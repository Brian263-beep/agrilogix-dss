# Stage 2: Feature Selection and Data-Leakage Prevention

## Learning goal

In this stage, we decide what information each model is allowed to see.

- A **feature** is an input clue supplied to a model.
- A **target** is the answer the model learns to predict.
- **Data leakage** happens when an input reveals information that would not be
  available when the real prediction is made.

Think of an examination: features are the facts a student learned before the exam.
Leakage is like secretly giving the student the marking guide.

## Why this stage matters

A leaking model can achieve excellent test scores but fail in real life. For
example, `storage_status` already contains values such as Hotspot. It must not be
used to predict `storage_hotspot_label`, because it tells the model the answer.

## Run Stage 2 in IntelliJ IDEA

1. Open the project in IntelliJ.
2. In the Project panel, open `src/main/java`.
3. Expand `zw.ac.msu.gmbdss`.
4. Open `FeatureSelectionApp.java`.
5. Find `public static void main(String[] args)`.
6. Click the green triangle beside the method.
7. Select **Run 'FeatureSelectionApp.main()'**.
8. Read the Stage 2 report in the Run window.

The message `Validation result: PASSED` means every selected column exists and no
column is simultaneously selected and excluded.

## Run Stage 2 from IntelliJ's Terminal

Open **View > Tool Windows > Terminal**, then run:

```powershell
mvn compile exec:java -Dexec.mainClass=zw.ac.msu.gmbdss.FeatureSelectionApp
```

Run the automated tests with:

```powershell
mvn test
```

## Java files and their jobs

- `ModelFeaturePlan.java`: holds one model's target, inputs, and exclusions.
- `FeatureCatalog.java`: contains the actual feature choices for all three models.
- `FeaturePlanValidator.java`: checks the choices for mistakes.
- `FeatureSelectionReport.java`: prints and saves the choices.
- `FeatureSelectionApp.java`: starts the Stage 2 program.

## The three targets

1. Demand forecasting target: `quantity_demanded_units`
2. Storage classification target: `storage_hotspot_label`
3. Efficiency regression target: `distribution_efficiency_pct`

The target is never included in its own input list.

## Examples of safe features

- `month`: captures seasonal farming cycles.
- `depot_id`: allows the model to learn differences between depots.
- `product_id`: allows the demand model to distinguish products.
- `rainfall_mm`: weather can influence agricultural input requirements.
- `distance_from_hub_km`: distance can influence distribution performance.
- `planned_delivery_days`: known before a delivery is completed.

## Examples of leakage

- `storage_status` directly reveals whether storage is already a hotspot.
- `warehouse_utilization_pct` directly creates the hotspot label.
- `delivery_delay_days` helps create the efficiency target.
- `trips_completed` is only known after distribution has taken place.
- `backorder_units` is calculated after current demand is known.

## Generated report

Running the application creates:

```text
reports/stage_02_feature_plan.csv
```

Open it in IntelliJ or a spreadsheet application. Every column is marked as
`TARGET`, `SELECTED FEATURE`, or `EXCLUDED`, with a reason.

## Your practical exercise

After running Stage 2, answer these questions:

1. What is the difference between a feature and a target?
2. Why is `dataset_split` excluded from all models?
3. Why would `warehouse_utilization_pct` make the hotspot model dishonest?
4. Name three weather, location, or seasonal features selected for demand forecasting.
5. Why is actual demand excluded from advance distribution-efficiency prediction?
6. How many selected inputs does each model have?

## Expected conclusion

At the end of Stage 2, every model has a documented, validated feature plan. The
next stage will read only these columns, clean their values, and convert text such
as depot names or product categories into numbers that machine-learning algorithms
can understand.
