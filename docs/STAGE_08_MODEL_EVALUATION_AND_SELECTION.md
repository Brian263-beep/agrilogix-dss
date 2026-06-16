# Stage 8: Final Model Evaluation and Selection

## Learning goal

Stage 8 brings together the baseline and final test results for all three project
objectives. It answers:

> Which trained models should be integrated into the DSS, and under what conditions?

No model is retrained in this stage. Java reads the saved reports and model files,
performs comparisons, and creates an evidence-based selection register.

## Why model selection is necessary

Successfully training a model does not automatically make it suitable for use.
A model must:

1. Beat a sensible baseline on unseen data.
2. Use metrics appropriate for its task.
3. Have limitations that are understood and documented.
4. Produce a model file that exists and can be deployed.

## Run Stage 8 in IntelliJ IDEA

1. Open `src/main/java/zw/ac/msu/gmbdss`.
2. Open `ModelEvaluationApp.java`.
3. Click the green triangle beside `main`.
4. Select **Run 'ModelEvaluationApp.main()'**.
5. Read the decision, evidence, limitation, and recommendation for each model.

## Run from IntelliJ's Terminal

```powershell
mvn compile exec:java -Dexec.mainClass=zw.ac.msu.gmbdss.ModelEvaluationApp
```

Run automated checks with:

```powershell
mvn test
```

## Decision rules

### Demand and efficiency regression

A model is selected when it improves test MAE and RMSE and does not degrade
R-squared compared with the baseline.

### Hotspot classification

Accuracy is not enough because Normal records are much more common. Selection
focuses on:

- Recall
- F1-score
- Balanced accuracy
- ROC-AUC as supporting ranking evidence

## Final decisions

### Demand LSTM: selected

The LSTM improved MAE, RMSE, R-squared, and MAPE. The improvement is modest, so the
seasonal baseline should remain available for performance monitoring.

### Efficiency Random Forest: selected

The model improved all regression metrics and changed R-squared from negative to
positive. It is appropriate for planning estimates, with ongoing monitoring.

### Hotspot Random Forest: pilot with human review

The classifier outperformed the always-Normal baseline and produced strong ROC-AUC.
However, test recall was only 21.54%, meaning it missed many actual hotspots.

It should therefore produce ranked risk alerts for staff review, not autonomous
storage decisions.

## Generated reports

```text
reports/stage_08_model_selection_register.csv
reports/stage_08_final_model_evaluation.md
```

The CSV supports analysis and charts. The Markdown report provides ready-to-edit
material for the project results chapter.

## Java files and their jobs

- `MetricTable.java`: reads metrics from earlier stage reports.
- `ModelEvaluationService.java`: calculates comparisons and decisions.
- `ModelDecision.java`: stores evidence, limitations, and recommendations.
- `ModelEvaluationReport.java`: generates terminal, CSV, and Markdown reports.
- `ModelEvaluationApp.java`: starts Stage 8.

## Your practical exercise

1. Why is training success different from model selection?
2. Why is the LSTM improvement described as modest?
3. Why is the hotspot model not approved for autonomous use?
4. What does positive R-squared add to the efficiency-model evidence?
5. Why should a baseline remain in the deployed monitoring process?
6. Which two models are selected for DSS integration?

## Expected conclusion

Stage 8 creates a defensible record of why each model was selected, restricted, or
recommended for further work. The next stage can load the selected artifacts and
expose prediction functions through the Java decision-support application.
