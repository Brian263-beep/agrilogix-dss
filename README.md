# AgriLogix DSS

AgriLogix DSS is a Java machine-learning decision support system for agricultural input demand forecasting, storage hotspot identification, and distribution efficiency planning.

The project was built as an academic big-data and analytics prototype. It uses a synthetic operational dataset, trains machine-learning models, and presents predictions through a secure Java Swing desktop interface.

## What The System Does

The DSS helps answer three practical planning questions:

1. **Input demand:** how many units may be needed next month?
2. **Storage hotspot risk:** which depot or warehouse may face storage pressure?
3. **Distribution efficiency:** is the planned delivery operation likely to perform well?

The system also includes an **Executive Overview** screen that turns model outputs into simple management insights, priority actions, and governance notes.

## Main Features

- Synthetic big-data style agricultural operations dataset with depots, products, prices, stock, rainfall, demand, storage, and delivery fields.
- Java 17 and Maven project structure.
- LSTM demand forecasting model using Deeplearning4j.
- Random Forest storage hotspot classifier using Weka.
- Random Forest distribution efficiency regressor using Weka.
- Lagged next-month models for more practical future planning.
- 25-day daily-record workflow for predicting the next month from recent operational records.
- Secure login with password hashing, temporary password reset, and account lockout.
- Hash-chained audit trail for login, logout, and prediction events.
- Interactive Java Swing GUI with validation on user entries.
- Executive summary that updates after predictions are generated.
- JUnit tests for preprocessing, model services, security, GUI parsing, and prediction workflows.

## Suggested Repository Name

Use:

```text
agrilogix-dss
```

Suggested GitHub description:

```text
Java machine-learning decision support system for agricultural demand forecasting, storage hotspot detection, and distribution efficiency planning.
```

## Technology Stack

- Java 17
- Apache Maven
- Java Swing
- Deeplearning4j and ND4J
- Weka
- Apache Commons CSV
- Apache Commons Math
- JUnit 5

## Project Structure

```text
src/main/java/zw/ac/msu/gmbdss
  baseline/       Simple baseline models used for comparison
  config/         Shared project paths
  data/           Dataset inspection and summary tools
  demand/         LSTM demand forecasting model
  efficiency/     Distribution efficiency model
  evaluation/     Model comparison and selection reports
  features/       Feature selection and validation
  gui/            Java Swing user interface
  hotspot/        Storage hotspot model
  lagged/         Lagged next-month model training and prediction
  preprocessing/  Cleaning, transformation, scaling, encoding
  security/       Login, password hashing, and audit trail
  service/        DSS service layer used by the GUI

outputs/          Generated datasets and screenshots
docs/             Project documentation
models/           Trained model artifacts, generated locally
reports/          Generated evaluation reports
runtime/          Local security and audit files, not committed
work/             Dataset generation scripts
```

Note: some internal package names and generated dataset filenames still keep the original academic project abbreviation for compatibility. The public system name is now **AgriLogix DSS**.

## How To Run The DSS

Install these first:

- Java 17
- Maven
- Git
- IntelliJ IDEA

Open the project folder in IntelliJ as a Maven project.

Run the graphical system from:

```text
src/main/java/zw/ac/msu/gmbdss/DecisionSupportGuiApp.java
```

Or run from PowerShell:

```powershell
mvn compile exec:java -Dexec.mainClass=zw.ac.msu.gmbdss.DecisionSupportGuiApp
```

First-run login:

```text
Username: admin
Temporary password: ChangeMe@2026
```

The system will ask you to replace the temporary password.

## How To Test The Project

```powershell
mvn test
```

The test suite checks preprocessing, model services, prediction workflows, security, and GUI input parsing.

## Dataset

The project uses generated synthetic operational data for academic model development. Main files are:

- `outputs/gmb_dss_synthetic_dataset.csv`
- `outputs/gmb_storage_hotspots.csv`
- `outputs/gmb_depots_lookup.csv`
- `outputs/gmb_products_lookup.csv`
- `outputs/gmb_data_dictionary.csv`

The dataset includes:

- depot and region details
- agricultural products
- monthly demand
- stock levels
- storage capacity
- rainfall and temperature
- planned delivery days
- truck capacity
- fuel price
- hotspot labels
- distribution efficiency values

Because the data is synthetic, it is suitable for learning, demonstration, and model-development practice without exposing confidential operational records.

## Screenshots

Screenshots are stored in `outputs/`:

- `outputs/stage_10_gui_preview.png`
- `outputs/stage_10_monthly_forecast_preview.png`
- `outputs/stage_10_hotspot_preview.png`
- `outputs/stage_10_efficiency_preview.png`
- `outputs/stage_11_secure_login.png`

## Documentation

Start here:

- [System Walkthrough](docs/SYSTEM_WALKTHROUGH.md)
- [System Documentation](docs/SYSTEM_DOCUMENTATION.md)
- [GitHub Publishing Guide](docs/GITHUB_PUBLISHING_GUIDE.md)
- [DSI436 Module Alignment](docs/DSI436_MODULE_GUIDE_AND_PROJECT_ALIGNMENT.md)

Stage-by-stage learning notes:

- [Stage 1: Understanding the Dataset](docs/STAGE_01_DATA_UNDERSTANDING.md)
- [Stage 2: Feature Selection](docs/STAGE_02_FEATURE_SELECTION.md)
- [Stage 3: Data Preprocessing](docs/STAGE_03_DATA_PREPROCESSING.md)
- [Stage 4: Baseline Models](docs/STAGE_04_BASELINE_MODELS.md)
- [Stage 5: Random Forest Hotspot Model](docs/STAGE_05_RANDOM_FOREST_HOTSPOT_MODEL.md)
- [Stage 6: LSTM Demand Forecasting](docs/STAGE_06_LSTM_DEMAND_FORECASTING.md)
- [Stage 7: Distribution Efficiency Model](docs/STAGE_07_DISTRIBUTION_EFFICIENCY_MODEL.md)
- [Stage 8: Model Evaluation and Selection](docs/STAGE_08_MODEL_EVALUATION_AND_SELECTION.md)
- [Stage 9: Java Decision Support Service](docs/STAGE_09_JAVA_DECISION_SUPPORT_SERVICE.md)
- [Stage 10: Graphical User Interface](docs/STAGE_10_GRAPHICAL_USER_INTERFACE.md)
- [Stage 11: 25-Day Predictions, Security and Audit](docs/STAGE_11_25_DAY_SECURITY_AND_AUDIT.md)
- [Stage 12: Lagged Next-Month Models](docs/STAGE_12_LAGGED_NEXT_MONTH_MODELS.md)

## Generated Files

The `.gitignore` excludes generated or sensitive files:

```text
target/
.idea/
runtime/
models/*.zip
models/*.model
reports/*.csv
reports/*.json
*.log
```

This keeps GitHub clean and avoids publishing local runtime credentials or large generated artifacts.

If a fresh clone does not have model files, run the training apps:

```text
DemandLstmApp.java
HotspotModelApp.java
EfficiencyModelApp.java
LaggedNextMonthModelApp.java
```

## Academic Scope

This is an academic prototype. The predictions are decision-support recommendations, not automatic operational approvals. A production deployment would require real operational data, database storage, central authentication, stronger governance controls, and continuous model monitoring.
