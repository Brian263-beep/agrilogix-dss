# AgriLogix DSS System Documentation

## 1. System Overview

AgriLogix DSS is a Java desktop application that helps agricultural operations staff make better planning decisions using machine-learning predictions.

In simple terms, the system answers three questions:

1. **How much input demand should we expect next month?**
2. **Which depot may face storage pressure?**
3. **How efficient is the proposed distribution plan likely to be?**

The system then translates those model outputs into executive-friendly recommendations through the **Executive Overview** screen.

## 2. Main Users

| User | What they do in the DSS |
|---|---|
| Depot officer | Enters depot, product, stock, demand, and delivery records. |
| Distribution planner | Uses efficiency predictions to improve delivery plans. |
| Storage manager | Reviews hotspot risk and capacity pressure. |
| Executive/manager | Reads the Executive Overview for high-level decisions. |
| Administrator | Manages access and verifies the audit trail. |

## 3. High-Level Architecture

```mermaid
flowchart LR
    A["Synthetic agricultural operations dataset"] --> B["Data cleaning and preprocessing"]
    B --> C["Feature selection"]
    C --> D["Model training"]
    D --> E["Saved models"]
    E --> F["Java DSS service layer"]
    F --> G["Swing graphical interface"]
    G --> H["Executive recommendations"]
    G --> I["Audit trail"]
```

The project is organized in stages so the development process follows the big-data life cycle:

1. Understand the problem and data.
2. Prepare and clean the dataset.
3. Select useful features.
4. Build baseline models.
5. Train machine-learning models.
6. Evaluate the models.
7. Integrate them into a DSS.
8. Present the results through a GUI.
9. Add security, audit, and executive interpretation.

## 4. Dataset Section

The dataset is stored mainly in `outputs/`.

Important files:

| File | Purpose |
|---|---|
| `gmb_dss_synthetic_dataset.csv` | Main operational dataset used for model development. |
| `gmb_storage_hotspots.csv` | Hotspot-focused dataset for storage risk modelling. |
| `gmb_depots_lookup.csv` | Depot names, regions, and depot metadata. |
| `gmb_products_lookup.csv` | Product information for agricultural input commodities. |
| `gmb_data_dictionary.csv` | Explains dataset columns. |
| `gmb_dataset_summary.json` | Generated summary of the dataset. |

The dataset includes realistic planning fields such as:

- depot ID
- depot region
- product ID
- month
- input demand
- selling price
- rainfall
- temperature
- opening stock
- available stock
- storage capacity
- planned delivery days
- truck capacity
- trips planned
- fuel price
- hotspot label
- distribution efficiency

Because this is an academic project, the dataset is synthetic. That means it is generated to look realistic, but it does not expose confidential operational records.

## 5. Data Preprocessing Section

Package:

```text
src/main/java/zw/ac/msu/gmbdss/preprocessing
```

This section prepares the raw dataset before modelling.

It handles:

- missing values
- invalid numbers
- categorical encoding
- scaling numeric features
- feature schema definition
- transformed training rows
- preprocessing reports

Main files:

| File | Role |
|---|---|
| `PreprocessingPipeline.java` | Runs the cleaning and transformation process. |
| `PreprocessingModel.java` | Stores transformation rules. |
| `FeatureSchema.java` | Defines which columns are numeric or categorical. |
| `NumericStatistics.java` | Stores mean, minimum, maximum, and other numeric summaries. |
| `PreprocessingReport.java` | Produces preprocessing output reports. |

Layman's explanation: this section turns messy operational records into a clean format that machine-learning models can understand.

## 6. Feature Selection Section

Package:

```text
src/main/java/zw/ac/msu/gmbdss/features
```

This section decides which columns should be used by each model.

For example:

- Demand forecasting needs historical demand, price, rainfall, temperature, and stock.
- Storage hotspot prediction needs capacity, stock pressure, weather, and depot-related variables.
- Distribution efficiency prediction needs delivery days, truck capacity, trips, stock, demand, and fuel price.

Main files:

| File | Role |
|---|---|
| `FeatureCatalog.java` | Lists available features. |
| `ModelFeaturePlan.java` | Defines the selected features for each model. |
| `FeaturePlanValidator.java` | Checks that feature plans are valid. |
| `FeatureSelectionReport.java` | Generates the feature selection report. |

Layman's explanation: feature selection is like choosing the right ingredients before cooking. The model should receive useful columns, not every column blindly.

## 7. Baseline Model Section

Package:

```text
src/main/java/zw/ac/msu/gmbdss/baseline
```

Baseline models are simple models used for comparison.

They answer: **Is our machine-learning model actually better than a simple rule?**

Examples:

- Historical average for demand.
- Majority class for hotspot classification.
- Basic regression and classification metrics.

Main files:

| File | Role |
|---|---|
| `HistoricalAverageBaseline.java` | Predicts using previous average values. |
| `MajorityClassBaseline.java` | Predicts the most common class. |
| `RegressionMetricsCalculator.java` | Calculates regression errors. |
| `ClassificationMetricsCalculator.java` | Calculates classification performance. |
| `BaselineEvaluationService.java` | Runs baseline comparisons. |

Layman's explanation: before trusting an advanced model, we compare it against a simple common-sense method.

## 8. Demand Forecasting Section

Package:

```text
src/main/java/zw/ac/msu/gmbdss/demand
```

This section predicts next-month input demand.

Model used:

```text
Deeplearning4j LSTM neural network
```

The LSTM uses 12 months of previous records to forecast the next month.

Main files:

| File | Role |
|---|---|
| `DemandLstmTrainer.java` | Trains the LSTM model. |
| `DemandLstmService.java` | Provides model training and reporting services. |
| `DemandSequenceBuilder.java` | Converts monthly records into 12-month sequences. |
| `DemandScalingModel.java` | Scales demand inputs and outputs. |
| `DemandObservation.java` | Represents one demand record. |

Layman's explanation: the demand model studies the previous 12 months and uses that pattern to estimate the next month.

## 9. Storage Hotspot Section

Package:

```text
src/main/java/zw/ac/msu/gmbdss/hotspot
```

This section predicts whether a depot may become a storage hotspot.

Model used:

```text
Weka Random Forest classifier
```

The output is a probability and risk level:

| Risk level | Meaning |
|---|---|
| HIGH | Immediate staff review required. |
| WATCH | Monitor the depot and verify capacity. |
| LOW | Continue normal monitoring. |

Main files:

| File | Role |
|---|---|
| `HotspotRandomForestTrainer.java` | Trains the Random Forest model. |
| `HotspotDatasetBuilder.java` | Builds the hotspot training dataset. |
| `HotspotModelService.java` | Runs training and reporting. |
| `HotspotEvaluation.java` | Stores evaluation results. |
| `RocAucCalculator.java` | Calculates ROC-AUC performance. |

Layman's explanation: the hotspot model looks for depot conditions that suggest storage pressure may become serious.

## 10. Distribution Efficiency Section

Package:

```text
src/main/java/zw/ac/msu/gmbdss/efficiency
```

This section estimates how efficient a distribution plan is likely to be.

Model used:

```text
Weka Random Forest regressor
```

The result is interpreted as:

| Band | Meaning |
|---|---|
| STRONG | Efficiency is expected to be high. |
| ACCEPTABLE | Plan is usable but should still be monitored. |
| NEEDS ATTENTION | The plan should be reviewed before approval. |

Main files:

| File | Role |
|---|---|
| `EfficiencyRandomForestTrainer.java` | Trains the efficiency model. |
| `EfficiencyDatasetBuilder.java` | Builds the efficiency training dataset. |
| `EfficiencyModelService.java` | Runs training and reporting. |
| `EfficiencyTrainingResult.java` | Stores training results. |

Layman's explanation: the efficiency model checks whether the available stock, trucks, trips, delivery days, and demand look strong enough for the plan to work well.

## 11. Lagged Next-Month Model Section

Package:

```text
src/main/java/zw/ac/msu/gmbdss/lagged
```

This section improves the DSS by training models that predict the following month.

Instead of learning:

```text
This month's inputs -> this month's result
```

it learns:

```text
This month's inputs -> next month's result
```

Main files:

| File | Role |
|---|---|
| `LaggedDatasetBuilder.java` | Builds current-month to next-month training rows. |
| `LaggedNextMonthTrainer.java` | Trains lagged storage and efficiency models. |
| `LaggedNextMonthPredictor.java` | Loads and applies the lagged models. |
| `LaggedModelPaths.java` | Defines saved model file locations. |

Layman's explanation: this makes the system more practical because managers usually want to know what is likely to happen next month, not only what is happening now.

## 12. DSS Service Layer

Package:

```text
src/main/java/zw/ac/msu/gmbdss/service
```

This is the bridge between the models and the user interface.

It handles:

- loading trained models
- receiving input from GUI screens
- running predictions
- combining model outputs
- formatting results into decision-support objects
- aggregating 25 daily records into one monthly summary

Main files:

| File | Role |
|---|---|
| `GmbDecisionSupportService.java` | Main prediction service for demand, hotspot, and efficiency. |
| `NextMonthPredictionService.java` | Runs the combined 25-day next-month workflow. |
| `DailyOperationsAggregator.java` | Converts 25 daily records into monthly values. |
| `MonthlyDemandHistoryService.java` | Loads previous monthly records for demand forecasting. |
| `OperationalProfileService.java` | Loads depot and product profiles for the GUI. |

Layman's explanation: this section is the system's brain coordinator. It knows which model to call and how to package the answer.

## 13. Graphical User Interface

Package:

```text
src/main/java/zw/ac/msu/gmbdss/gui
```

The interface is built with Java Swing.

Main files:

| File | Role |
|---|---|
| `DecisionSupportGuiApp.java` | Starts the application. |
| `GmbDecisionSupportFrame.java` | Main DSS window. |
| `LoginDialog.java` | Login screen. |
| `NextMonthPredictionPanel.java` | 25-day next-month prediction tab. |
| `ExecutiveDashboardPanel.java` | Executive Overview tab. |
| `DemandForecastPanel.java` | Demand Forecast tab. |
| `OperationalModelPanel.java` | Shared form for hotspot and efficiency tabs. |
| `AuditTrailPanel.java` | Audit Trail tab. |
| `RecommendationCard.java` | Displays prediction result cards. |
| `GuiInputParser.java` | Validates user input. |
| `GuiTheme.java` | Controls colors, fonts, and styling. |

## 14. GUI Tabs Explained

### 14.1 Login Screen

The DSS starts with a login screen.

It protects the system by requiring a valid username and password. The first admin password is temporary and must be changed.

Security features:

- password hashing
- password salt
- temporary password replacement
- failed-login lockout
- role-aware session

### 14.2 25-Day Next Month Tab

This is the most practical operational screen.

Staff enter 25 daily records from the latest completed month. The system validates those records, aggregates them into a monthly summary, and predicts the next month.

It produces:

- next-month demand forecast
- next-month storage hotspot risk
- next-month distribution efficiency estimate
- executive narrative
- priority action
- governance note

Why 25 days? It gives the system enough recent operational records to represent a completed planning month while remaining practical for staff data entry.

### 14.3 Executive Overview Tab

This tab is designed for managers and executives.

It shows:

- combined 25-day outlook
- demand forecasting insight
- storage hotspot insight
- distribution efficiency insight
- executive narrative
- priority action
- governance and interpretation note

Layman's explanation: this screen converts technical model predictions into language that management can act on.

### 14.4 Demand Forecast Tab

This tab predicts demand for a selected depot and product.

Required workflow:

1. Enter depot ID.
2. Enter product ID.
3. Enter the latest completed month.
4. Load previous 12 records.
5. Generate forecast.

The model then predicts the month after the final record.

### 14.5 Storage Hotspot Tab

This tab estimates the probability that a depot may experience storage pressure.

Staff enter depot, stock, capacity, rainfall, demand, and related operational values. The DSS returns a risk level and recommended action.

### 14.6 Distribution Efficiency Tab

This tab estimates whether a delivery plan is efficient.

Staff enter values such as demand, stock, delivery days, truck capacity, trips planned, and fuel price. The DSS predicts expected efficiency and recommends whether the plan is strong, acceptable, or needs attention.

### 14.7 Audit Trail Tab

This tab is for administrators.

It records important events:

- login success
- login failure
- password change
- demand prediction
- hotspot prediction
- efficiency prediction
- 25-day prediction
- logout

The audit trail uses a hash chain. This means each row is linked to the previous row. If someone changes an older audit record, the integrity check can detect it.

## 15. Security Section

Package:

```text
src/main/java/zw/ac/msu/gmbdss/security
```

Main files:

| File | Role |
|---|---|
| `AuthenticationService.java` | Handles login and password changes. |
| `PasswordHasher.java` | Hashes passwords using PBKDF2-SHA256. |
| `AuditTrailService.java` | Writes and verifies audit records. |
| `UserSession.java` | Stores the current logged-in user. |
| `UserRole.java` | Defines user roles. |

Runtime security files are stored in:

```text
runtime/security/users.properties
runtime/audit/audit-trail.csv
```

These files are intentionally excluded from Git because they contain local security and audit data.

## 16. Model Evaluation Section

Package:

```text
src/main/java/zw/ac/msu/gmbdss/evaluation
```

This section compares model results and records model-selection decisions.

Main files:

| File | Role |
|---|---|
| `ModelEvaluationService.java` | Runs final model evaluation. |
| `ModelEvaluationReport.java` | Stores evaluation outputs. |
| `ModelDecision.java` | Explains why a model was selected. |
| `MetricTable.java` | Formats metrics for reports. |

Reports are stored in `reports/`.

Example report files:

- `stage_08_final_model_evaluation.md`
- `stage_08_model_selection_register.csv`
- `stage_12_lagged_next_month_metrics.csv`

## 17. Main Application Entry Points

These Java files are useful when running individual stages:

| File | What it runs |
|---|---|
| `App.java` | Basic project entry point. |
| `PreprocessingApp.java` | Stage 3 preprocessing. |
| `FeatureSelectionApp.java` | Stage 2 feature selection. |
| `BaselineApp.java` | Stage 4 baseline models. |
| `DemandLstmApp.java` | Stage 6 demand LSTM training. |
| `HotspotModelApp.java` | Stage 5 hotspot model training. |
| `EfficiencyModelApp.java` | Stage 7 efficiency model training. |
| `ModelEvaluationApp.java` | Stage 8 model evaluation. |
| `DecisionSupportApp.java` | Stage 9 service demonstration. |
| `DecisionSupportGuiApp.java` | Full graphical DSS. |
| `LaggedNextMonthModelApp.java` | Stage 12 lagged next-month models. |

## 18. How A Prediction Flows Through The DSS

Example: staff run the 25-day next-month prediction.

```mermaid
flowchart TD
    A["Staff enters 25 daily records"] --> B["GUI validates fields"]
    B --> C["Daily records are aggregated"]
    C --> D["Previous 11 months are loaded"]
    D --> E["Demand LSTM predicts next-month demand"]
    C --> F["Lagged hotspot Random Forest predicts storage risk"]
    C --> G["Lagged efficiency Random Forest predicts distribution efficiency"]
    E --> H["Combined DSS result"]
    F --> H
    G --> H
    H --> I["Executive Overview updates"]
    H --> J["Audit trail records event"]
```

## 19. Validation Rules

The DSS validates entries before prediction.

Examples:

- Required fields cannot be empty.
- Dates must be valid.
- The 25-day workflow must contain exactly 25 records.
- Dates must belong to one month.
- Negative stock, demand, price, and capacity values are rejected.
- Temperature must be within a reasonable range.
- Truck capacity and fuel price must be realistic.
- Demand forecasting must have 12 previous monthly records.

Layman's explanation: validation stops bad data from entering the model and producing misleading recommendations.

## 20. What Makes This A Decision Support System

The project is not just a prediction script. It is a DSS because it combines:

- data collection
- preprocessing
- machine-learning models
- user-friendly interface
- validation
- recommendations
- executive explanation
- audit trail
- governance notes

The final decision still belongs to human managers. The system supports decisions; it does not replace decision-makers.

## 21. Known Limitations

- The dataset is synthetic, not live production data.
- The desktop app stores runtime files locally.
- The model should be retrained and validated with real operational records before production use.
- The efficiency model can be improved by adding route quality, vehicle condition, driver availability, and disruption data.
- A production system should use a database, centralized authentication, backups, encryption, and role-based access management.

## 22. Recommended Future Improvements

- Replace CSV storage with PostgreSQL or MySQL.
- Add Power BI dashboard exports.
- Add real-time data import from depot systems.
- Add more advanced geospatial hotspot analysis.
- Add model monitoring for drift and performance decay.
- Add PDF executive reports.
- Add user management screens for administrators.
- Add deployment packaging for Windows desktops.
