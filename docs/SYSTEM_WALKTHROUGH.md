# AgriLogix DSS System Walkthrough

This document explains the Decision Support System in simple language. It is written for a student, lecturer, reviewer, or developer opening the project for the first time.

## 1. What AgriLogix DSS Is

AgriLogix DSS is a desktop decision support system for agricultural operations.

It does not simply store records. It uses data and machine-learning models to help managers make better planning decisions.

The system focuses on three decisions:

1. Forecasting agricultural input demand.
2. Identifying storage hotspot risk.
3. Estimating distribution efficiency.

The word **DSS** means **Decision Support System**. This is important: the system supports human decision-making, but it does not replace managers.

## 2. Main System Flow

In simple terms, the project works like this:

```text
Dataset -> Cleaning -> Feature selection -> Model training -> Prediction service -> GUI -> Executive insight
```

Meaning:

1. The dataset provides historical examples.
2. Preprocessing cleans and prepares the data.
3. Feature selection chooses the useful columns.
4. Models learn patterns from the data.
5. The service layer loads the trained models.
6. The GUI allows staff to enter records.
7. The Executive Overview explains the prediction in management language.

## 3. Login Screen

The login screen appears before the main system opens.

Purpose:

- protect access to the DSS
- ensure only authorised users can use the system
- record login events in the audit trail

Security features:

- passwords are hashed
- a salt is used when hashing passwords
- the first admin password must be changed
- repeated failed login attempts can lock the account
- login success and failure events are audited

In layman's terms: the system does not save plain passwords. It saves a protected version of the password.

## 4. Main Dashboard Window

After login, the user sees the main AgriLogix DSS window.

The main window contains tabs:

- 25-Day Next Month
- Executive Overview
- Demand Forecast
- Storage Hotspot
- Distribution Efficiency
- Audit Trail

Each tab handles a different part of the decision-support process.

## 5. 25-Day Next Month Tab

This is the most practical planning screen.

The user enters 25 daily operational records from the latest completed month. The system then combines those daily records into one monthly summary.

The monthly summary is used to predict:

- next month's demand
- next month's storage risk
- next month's distribution efficiency

Why 25 records?

The idea is that a month of recent daily records gives the model a practical picture of what has been happening. It is enough data to represent recent operations without forcing staff to enter too much information.

Validation rules include:

- exactly 25 records must be entered
- dates must belong to the same month
- required fields cannot be empty
- stock, demand, price, and capacity cannot be negative
- unrealistic temperatures, truck capacity, and fuel prices are rejected

Output:

- demand forecast
- storage risk level
- efficiency estimate
- executive explanation
- recommended priority action
- governance note

## 6. Executive Overview Tab

This tab is built for managers and executives.

It brings together insights from all prediction modules.

It displays:

- combined 25-day outlook
- demand forecasting insight
- storage hotspot insight
- distribution efficiency insight
- executive narrative
- priority action
- governance and interpretation note

The Executive Overview is important because technical model results can be difficult to understand. This tab translates predictions into plain management language.

Example:

```text
The demand model expects 4,700 units next month.
Priority: confirm allocation before procurement planning.
Governance note: prediction should be reviewed with actual stock and field conditions.
```

## 7. Demand Forecast Tab

This tab predicts future input demand.

The user selects or enters:

- depot ID
- product ID
- latest completed month
- previous monthly demand records

Model used:

```text
LSTM neural network
```

What the model learns:

The LSTM studies time patterns. It looks at previous months and learns how demand changes over time.

Output:

- forecast month
- predicted demand units
- planning status
- recommendation

Layman's explanation:

If previous months show rising demand for a product at a depot, the model can use that pattern to estimate next month's demand.

## 8. Storage Hotspot Tab

This tab predicts whether a depot or warehouse may face storage pressure.

The user enters operational values such as:

- depot details
- stock
- storage capacity
- demand
- rainfall
- temperature
- warehouse utilisation

Model used:

```text
Random Forest classifier
```

Output:

- hotspot probability
- risk level
- recommendation

Risk levels:

| Level | Meaning |
|---|---|
| HIGH | urgent staff review required |
| WATCH | monitor and verify capacity |
| LOW | continue normal monitoring |

Layman's explanation:

The model checks whether current depot conditions look similar to past conditions that led to storage pressure.

## 9. Distribution Efficiency Tab

This tab estimates whether a distribution plan is likely to perform efficiently.

The user enters values such as:

- demand quantity
- available stock
- planned delivery days
- truck capacity
- trips planned
- fuel price
- distance or route-related values

Model used:

```text
Random Forest regressor
```

Output:

- predicted efficiency percentage
- performance band
- recommendation

Performance bands:

| Band | Meaning |
|---|---|
| STRONG | plan is expected to perform well |
| ACCEPTABLE | plan is usable but should be monitored |
| NEEDS ATTENTION | plan should be revised before approval |

Layman's explanation:

The model checks whether the planned resources look enough to meet demand efficiently.

## 10. Audit Trail Tab

The Audit Trail tab records important system actions.

It records:

- login success
- login failure
- password changes
- demand predictions
- storage predictions
- efficiency predictions
- 25-day next-month predictions
- logout events

The audit trail uses a hash chain.

In simple terms, each audit row is linked to the previous row. If someone edits an old row, the chain can reveal that the record may have been changed.

This supports:

- accountability
- traceability
- governance
- security review

## 11. Data Preprocessing Section

Code package:

```text
src/main/java/zw/ac/msu/gmbdss/preprocessing
```

Purpose:

Raw data cannot be sent directly into a machine-learning model. It must first be cleaned and converted into a model-friendly format.

This section handles:

- missing values
- invalid numbers
- numeric scaling
- categorical encoding
- transformed rows
- preprocessing reports

Layman's explanation:

Preprocessing is like preparing ingredients before cooking. The model needs clean, correctly shaped data.

## 12. Feature Selection Section

Code package:

```text
src/main/java/zw/ac/msu/gmbdss/features
```

Purpose:

Feature selection decides which columns are useful for each model.

For example:

- demand forecasting needs past demand, price, season, rainfall, and stock
- hotspot prediction needs capacity, stock pressure, and depot conditions
- efficiency prediction needs delivery days, trips, truck capacity, and demand

Layman's explanation:

The model should not be fed every column blindly. It should receive the columns that help answer the question.

## 13. Baseline Model Section

Code package:

```text
src/main/java/zw/ac/msu/gmbdss/baseline
```

Purpose:

Baseline models are simple comparison models.

They answer this question:

```text
Is the machine-learning model better than a simple rule?
```

Examples:

- predicting using historical average
- predicting the most common class

Layman's explanation:

Before trusting an advanced model, we compare it with a simple common-sense method.

## 14. Model Evaluation Section

Code package:

```text
src/main/java/zw/ac/msu/gmbdss/evaluation
```

Purpose:

This section checks how well the models perform.

It compares:

- baseline results
- final model results
- error metrics
- classification metrics
- model selection decisions

Examples of metrics:

- RMSE
- MAE
- accuracy
- precision
- recall
- ROC-AUC

Layman's explanation:

Evaluation tells us whether the model is reliable enough to use for decision support.

## 15. DSS Service Layer

Code package:

```text
src/main/java/zw/ac/msu/gmbdss/service
```

Purpose:

The service layer connects the trained models to the GUI.

It handles:

- loading saved models
- receiving user inputs
- running predictions
- combining model outputs
- preparing recommendation objects
- aggregating 25 daily records into one monthly summary

Layman's explanation:

The service layer is the coordinator. The GUI talks to the service layer, and the service layer talks to the models.

## 16. GUI Section

Code package:

```text
src/main/java/zw/ac/msu/gmbdss/gui
```

Purpose:

The GUI gives users a visual way to use the DSS.

Important files:

| File | Purpose |
|---|---|
| `DecisionSupportGuiApp.java` | starts the desktop application |
| `GmbDecisionSupportFrame.java` | main window |
| `LoginDialog.java` | login screen |
| `NextMonthPredictionPanel.java` | 25-day workflow |
| `ExecutiveDashboardPanel.java` | executive summary screen |
| `DemandForecastPanel.java` | demand forecasting screen |
| `OperationalModelPanel.java` | shared form for hotspot and efficiency |
| `AuditTrailPanel.java` | audit trail screen |
| `GuiInputParser.java` | validates user entries |
| `GuiTheme.java` | controls colours and styling |

## 17. Why This Project Qualifies As A DSS

This project is a DSS because it combines:

- data collection
- data cleaning
- machine learning
- prediction
- recommendations
- human-readable explanations
- security
- audit trail
- governance notes

The final decision still belongs to the human user.

## 18. Known Limitations

- The dataset is synthetic.
- The desktop app stores local runtime files.
- Production deployment would need a real database.
- Production deployment would need central authentication.
- Models should be retrained and validated using real operational records.
- The system should be monitored for model drift over time.

## 19. Recommended Improvements

Good future improvements include:

- PostgreSQL or MySQL database storage
- user management screen
- PDF executive report export
- Power BI dashboard integration
- route and map-based logistics analysis
- automatic model retraining
- REST API version of the DSS
- installer package for Windows

## 20. One-Sentence Project Summary

AgriLogix DSS is a Java-based machine-learning decision support system that helps agricultural managers forecast demand, detect storage risk, assess distribution efficiency, and understand predictions through an executive-friendly interface.
