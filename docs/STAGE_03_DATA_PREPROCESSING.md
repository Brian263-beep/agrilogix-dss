# Stage 3: Data Preprocessing

## Learning goal

Machine-learning algorithms work with numbers. Our dataset also contains text such
as `Mashonaland West`, `DPT-001`, and `Q1`. Stage 3 converts all selected inputs
into reliable numeric values without changing the original CSV files.

## Four jobs performed in this stage

1. **Validation:** confirm that expected numbers really contain numbers.
2. **Missing-value handling:** replace a missing number with the training average
   and represent missing text with a special category.
3. **Standardization:** put numerical features on a comparable scale.
4. **One-hot encoding:** convert text categories into columns containing 0 or 1.

## Important rule: learn from training data only

The preprocessing pipeline first reads rows marked `train`. It calculates averages,
standard deviations, and known category values from those rows only.

It then applies those same rules to `validation` and `test`. The later data is not
allowed to teach the pipeline anything. This prevents data leakage.

## Run Stage 3 in IntelliJ IDEA

1. Open the project in IntelliJ.
2. In the Project panel, open `src/main/java`.
3. Expand `zw.ac.msu.gmbdss`.
4. Open `PreprocessingApp.java`.
5. Click the green triangle beside `main`.
6. Select **Run 'PreprocessingApp.main()'**.
7. Wait while Java reads the datasets twice: once to learn and once to transform.
8. Read the report in the Run window.

`Preprocessing validation: PASSED` means every transformed value is a usable,
finite number.

## Run from IntelliJ's Terminal

Open **View > Tool Windows > Terminal** and run:

```powershell
mvn compile exec:java -Dexec.mainClass=zw.ac.msu.gmbdss.PreprocessingApp
```

Run all ordinary tests with:

```powershell
mvn test
```

## Understanding standardization

Consider two numerical features:

- Warehouse capacity might be `82,000` tonnes.
- Fuel price might be `1.45` USD per litre.

The capacity number is much larger, but that does not mean it should dominate the
model. We therefore calculate a z-score:

```text
scaled value = (original value - training average) / training standard deviation
```

A scaled value around `0` means close to the training average. A value of `1`
means roughly one standard deviation above the average.

## Understanding one-hot encoding

Suppose province has three possible values:

```text
Harare, Manicaland, Masvingo
```

Java creates three columns. A Masvingo row becomes:

```text
province=Harare      0
province=Manicaland  0
province=Masvingo    1
```

This avoids pretending that one province is mathematically larger than another.

## Missing and unknown values

- `__MISSING__` means the original cell was blank.
- `__UNKNOWN__` means validation or test data contains a category that did not
  appear in training data.

These special categories allow the program to continue safely instead of crashing.

## Java files and their jobs

- `FeatureSchema.java`: decides whether a selected feature is numeric or categorical.
- `NumericStatistics.java`: learns training averages and standard deviations.
- `PreprocessingPipeline.java`: fits and applies all preprocessing rules.
- `PreprocessingModel.java`: stores the learned rules.
- `PreprocessingReport.java`: displays and saves audit information.
- `PreprocessingApp.java`: starts Stage 3.

## Generated audit files

The application creates:

```text
reports/stage_03_preprocessing_summary.csv
reports/stage_03_feature_mapping.csv
reports/stage_03_input_demand_forecasting_preview.csv
reports/stage_03_storage_hotspot_identification_preview.csv
reports/stage_03_distribution_efficiency_prediction_preview.csv
```

The preview files contain only a few transformed rows. The full datasets are not
duplicated because future model code can transform rows directly in memory.

## Your practical exercise

After running Stage 3, answer these questions:

1. Why do we standardize warehouse capacity and fuel price?
2. What does a z-score close to zero mean?
3. Why should `province` not simply be numbered 1, 2, 3, and so on?
4. What is the difference between `__MISSING__` and `__UNKNOWN__`?
5. Why are preprocessing rules fitted only on training data?
6. How many machine-readable columns were produced for each model?

## Expected conclusion

At the end of Stage 3, the selected features have become clean numerical arrays.
The chronological split remains unchanged, and validation/test information has not
influenced the training rules. Stage 4 can now build baseline models.
