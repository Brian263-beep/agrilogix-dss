# DSI436: Big Data Analytics and Visualisation

**Programme:** B. Com in Data Science and Informatics  
**Level:** 3.2 / 4.2

This guide maps the AgriLogix DSS project to the DSI436 module. The Java machine-learning application is one part of the semester project. Python analytical notebooks/scripts and a Power BI dashboard remain required where the module specifies those tools.

## Unit 1: Big Data Foundations and the Big Data Life Cycle

### Module coverage

- Evolution of the data-driven economy.
- The 5Vs of Big Data: volume, velocity, variety, veracity, and value.
- Structured, semi-structured, and unstructured data.
- The 8-stage Big Data Life Cycle.
- Ethical and governance touchpoints.
- Mapping the semester project to the life cycle.

### AgriLogix project alignment

The project uses more than 50,000 structured operational records spanning depots, products, demand, stock, storage, logistics, prices, and weather. The lifecycle is:

1. Problem definition.
2. Data acquisition.
3. Storage and governance.
4. Cleaning and preparation.
5. Exploration and statistical analysis.
6. Modelling and evaluation.
7. Deployment and visualisation.
8. Monitoring, auditing, and improvement.

Evidence includes Stages 1-12, the generated datasets, trained models, GUI, validation, authentication, and audit trail.

## Unit 2: Problem Definition, Domain Context and Strategic Framing

### Module coverage

- Informatics domains.
- Stakeholder analysis.
- KPI identification.
- Business and policy problem formulation.
- Decision-support frameworks.
- Practical deliverable: Domain and Problem Statement.

### AgriLogix project alignment

**Domain:** Agriculture, grain marketing, input supply, warehousing, and logistics in Zimbabwe.

**Problem:** Agricultural operations managers require earlier evidence for deciding how many inputs depots need, which depots may face storage pressure, and whether distribution plans are likely to perform efficiently.

**Stakeholders:** executives, depot managers, warehouse staff, logistics planners, procurement teams, ICT/security staff, farmers, suppliers, regulators, and researchers.

**Core KPIs:** forecast MAE/RMSE/MAPE, hotspot recall/F1/balanced accuracy, warehouse utilisation, stockout days, delivery delay, trips completed, distribution efficiency, backorders, and audit compliance.

## Unit 3: Data Acquisition, Storage and Governance

### Module coverage

- Public repositories, APIs, and open-data portals.
- Ethical sourcing.
- Data governance.
- Loading data with Pandas.
- Database and cloud-storage concepts.
- Practical deliverable: Dataset justification and loading scripts.

### AgriLogix project alignment

The current training data is a documented synthetic dataset designed around realistic Zimbabwean agricultural depots, regions, products, prices, weather, storage, and logistics. Synthetic data avoids exposing confidential operational or personal information during development.

Required DSI436 additions:

- A Python/Pandas loading script.
- Source register and dataset justification.
- Data ownership, classification, retention, and access-control matrix.
- Proposed production storage architecture, such as PostgreSQL plus controlled analytics storage.

## Unit 4: Data Cleaning, Preparation and Performance Optimisation

### Module coverage

- Missing values.
- Outlier detection and treatment.
- Transformation and validation.
- Feature engineering.
- Sampling and aggregation.
- Practical deliverable: Cleaned and optimised dataset.

### AgriLogix project alignment

Stage 3 performs numeric scaling, categorical encoding, missing-value treatment, unknown-category handling, leakage prevention, and chronological splitting. Stage 11 validates and aggregates 25 daily records into monthly features. Stage 12 adds lagged current-month-to-next-month model construction.

Evidence:

- `PreprocessingPipeline.java`.
- `PreprocessingModel.java`.
- `DailyOperationsAggregator.java`.
- Stage 3 preprocessing reports.
- Automated validation tests.

## Unit 5: Descriptive and Statistical Analytics

### Module coverage

- Central tendency and dispersion.
- Distribution analysis.
- Statistical summaries.
- Decision-oriented interpretation.
- Tool: Matplotlib.
- Practical deliverable: Statistical visualisations and interpretations.

### AgriLogix project alignment

The Java project calculates model metrics and dataset summaries, but DSI436 still requires a Python analytical output containing:

- Mean, median, standard deviation, minimum, maximum, and quartiles.
- Demand, price, stock, utilisation, delay, and efficiency distributions.
- Histograms, boxplots, and interpreted business findings using Matplotlib.

## Unit 6: Exploratory, Multivariate and Time-Series Analysis

### Module coverage

- Correlation analysis.
- Heatmaps and pairplots.
- Category comparison and segmentation.
- Trend and seasonality analysis.
- Interaction effects.
- Tools: Seaborn and Matplotlib.
- Practical deliverable: EDA and advanced analytical report.

### AgriLogix project alignment

The LSTM already models seasonality using sine/cosine month features and a 12-month sequence. The DSI436 analytical report should additionally include:

- Correlation heatmaps.
- Product, depot, province, and operational-region comparisons.
- Monthly and seasonal demand trends.
- Storage-hotspot segmentation.
- Relationships among rainfall, temperature, stock, delays, and efficiency.
- Written interpretation of correlation versus causation.

## Unit 7: Business Intelligence Data Modelling

### Module coverage

- Data-model design principles.
- Star schemas.
- Relationships and calculated columns.
- Enterprise BI preparation.
- Tool: Power BI.
- Practical deliverable: Power BI data model.

### Proposed AgriLogix star schema

**Fact tables:**

- `FactInputOperations`.
- `FactStorageMonthly`.
- `FactDistribution`.
- `FactModelPredictions`.

**Dimensions:**

- `DimDate`.
- `DimDepot`.
- `DimProduct`.
- `DimRegion`.
- `DimUser` for governed audit reporting.

Keys should be stable IDs, with one-to-many relationships from dimensions to facts.

## Unit 8: Dashboard Design, KPI Engineering and Visual Communication

### Module coverage

- KPI development.
- Executive-dashboard principles.
- Filters, slicers, and drill-down.
- Visual best practices and usability.
- Tool: Power BI.
- Practical deliverable: Interactive dashboard.

### Proposed dashboard pages

1. Executive overview.
2. Input demand forecast accuracy.
3. Depot storage risk map and hotspot watch list.
4. Distribution performance and delay analysis.
5. Product and regional drill-down.
6. Model monitoring and audit compliance.

The Java **Executive Overview** is the operational prototype for these principles. It is module-aware: demand, storage, distribution, and the combined 25-day workflow each publish executive insights when predictions are generated. The assessed DSI436 deliverable should still extend the same KPIs in Power BI using filters, maps, drill-down, time intelligence, and historical comparisons.

Recommended slicers include date, province, operational region, depot, product category, product, risk status, and prediction status.

## Unit 9: Advanced Analytics and Integration

### Module coverage

- DAX measures and time intelligence.
- Scenario analysis.
- Python visuals in Power BI.
- Python versus Power BI comparison.
- Practical deliverable: Advanced outputs and integrated visuals.

### AgriLogix project alignment

Recommended DAX measures include year-to-date demand, month-on-month demand growth, average efficiency, hotspot rate, on-time delivery rate, stockout rate, forecast error, and rolling three-month demand.

The Stage 11 25-day workflow supports scenario analysis. Python visuals can show forecast residual distributions, feature relationships, and time-series confidence analysis alongside Power BI operational visuals.

## Unit 10: Data Storytelling, Ethics, Governance and Industry Integration

### Module coverage

- Executive narrative construction.
- Stakeholder communication.
- Bias detection and ethical risks.
- Privacy and governance.
- End-to-end industry integration.
- Education 5.0 and Vision 2030 alignment.
- Final deliverable: Comprehensive report and professional dashboard.

### AgriLogix project alignment

The final narrative should explain the operational problem, evidence, model limitations, recommended actions, and expected public value.

Key ethical risks include:

- Synthetic-to-real data differences.
- Regional or depot representation bias.
- Missed storage hotspots.
- Automation bias among staff.
- Unauthorised access to operational information.
- Using predictions without human review.

Controls implemented include leakage prevention, chronological evaluation, human-review warnings, login, password hashing, lockout, role-aware sessions, validation, and a tamper-evident audit trail.

The project supports Education 5.0 through problem solving, innovation, applied research, and an industry-oriented prototype. It supports Vision 2030 through improved agricultural planning, food-system resilience, logistics efficiency, and evidence-based public-enterprise management.

## Final DSI436 Deliverable Checklist

- Domain and problem statement.
- Stakeholder and KPI analysis.
- Dataset justification and ethical-source register.
- Pandas loading and cleaning scripts.
- Cleaned analytical dataset.
- Matplotlib statistical visualisations.
- Seaborn multivariate and time-series EDA.
- Power BI star schema.
- Interactive executive dashboard.
- DAX and scenario analysis.
- Python visuals embedded in Power BI.
- Ethics, privacy, bias, and governance assessment.
- Java DSS prototype with trained models.
- Login, validation, audit trail, and model-monitoring plan.
- Comprehensive professional report and presentation.
