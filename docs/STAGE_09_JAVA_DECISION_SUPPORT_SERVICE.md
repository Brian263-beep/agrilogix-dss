# Stage 9: Java Decision Support Service

## 1. What this stage means

The three machine-learning models are already trained. Stage 9 connects them to one Java class that another part of the DSS can call.

Think of `GmbDecisionSupportService` as a receptionist:

1. It receives operational information.
2. It prepares that information in the same format used during training.
3. It sends the prepared numbers to the correct model.
4. It changes the raw model output into a practical recommendation.

This stage does not retrain the models.

## 2. The three service methods

### Demand forecasting

```java
DemandForecastResult result = service.forecastDemand(request);
```

The request needs a depot ID, product ID, and exactly 12 consecutive months of history. The result contains the next month, predicted demand units, and a planning recommendation.

### Storage hotspot identification

```java
HotspotPredictionResult result = service.identifyStorageHotspot(inputs);
```

The result contains a hotspot probability, risk level, and whether staff review is required. This remains a supervised pilot because Stage 8 showed low recall.

### Distribution efficiency prediction

```java
EfficiencyPredictionResult result = service.predictDistributionEfficiency(inputs);
```

The result contains the expected efficiency percentage, a performance band, and a planning recommendation.

## 3. Run Stage 9 in IntelliJ IDEA

1. Open the project in IntelliJ IDEA.
2. In the Project panel, open `src/main/java`.
3. Open the package `zw.ac.msu.gmbdss`.
4. Double-click `DecisionSupportApp.java`.
5. Find the green triangle beside `public static void main`.
6. Click the triangle.
7. Select **Run 'DecisionSupportApp.main()'**.
8. Wait while Java loads the LSTM and two Random Forest files.
9. Read the three result sections in the Run window.

The first run can take several seconds because the trained efficiency forest is about 45 MB.

## 4. Understanding the demonstration

The demonstration selects genuine records from the 2025 test period.

- **Prediction** is what the model produces using allowed advance information.
- **Test reference** is the real recorded result, shown afterwards for learning and comparison.
- The test reference is not supplied to the model.

The application also saves `reports/stage_09_prediction_demo.csv`.

## 5. Important safety rules

- A forecast is an estimate, not a guaranteed future quantity.
- A LOW hotspot risk does not prove that a depot is safe because the pilot model can miss hotspots.
- Staff should review HIGH and WATCH hotspot alerts.
- Efficiency predictions should support planning, not automatically approve a delivery plan.
- Operational data must use the same units and meanings as the training dataset.

## 6. Main Stage 9 files

- `DecisionSupportApp.java`: runs the demonstration.
- `GmbDecisionSupportService.java`: loads models and provides prediction methods.
- `DemandForecastRequest.java`: describes the information needed by the LSTM.
- `DemandForecastResult.java`: contains the demand recommendation.
- `HotspotPredictionResult.java`: contains storage risk information.
- `EfficiencyPredictionResult.java`: contains the efficiency estimate.
- `Stage9DemoDataLoader.java`: selects test examples for the demonstration.
- `Stage9PredictionReport.java`: writes the demonstration CSV report.

## 7. What comes next

The service layer is ready to be connected to a user interface or REST API. A later stage can add forms where operations staff enter information and view the recommendations.
