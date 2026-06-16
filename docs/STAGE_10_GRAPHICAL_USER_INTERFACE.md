# Stage 10: Graphical User Interface

## 1. What was created

Stage 10 adds a Java Swing desktop application for operations staff. Staff no longer need to run predictions from console code.

The application has three tabs:

1. **Demand Forecast**: predicts next month's input demand from 12 months of history.
2. **Storage Hotspot**: estimates the probability that a depot will experience critical storage pressure.
3. **Distribution Efficiency**: estimates the expected efficiency of a proposed distribution plan.

The later secured version also includes an **Executive Overview** tab. This tab updates whenever any prediction module is generated, so executives can view demand, storage, distribution, and combined 25-day insights in one place.

Java Swing is included with Java 17, so no extra GUI dependency was required.

## 2. Run the interface in IntelliJ IDEA

1. Open the project in IntelliJ IDEA.
2. In the Project panel, open `src/main/java`.
3. Open the package `zw.ac.msu.gmbdss`.
4. Double-click `DecisionSupportGuiApp.java`.
5. Find the green triangle beside `public static void main`.
6. Click the triangle.
7. Select **Run 'DecisionSupportGuiApp.main()'**.
8. The AgriLogix DSS window will open.
9. Wait until the bottom status bar says that all three models loaded successfully.

Model loading normally takes several seconds because the efficiency Random Forest is approximately 45 MB.

## 3. Demand Forecast tab

The normal monthly workflow is:

1. Enter the depot ID.
2. Enter the product ID.
3. Enter the latest completed month using `YYYY-MM-DD`.
4. Select **Load Previous Records**.
5. Check the 12 records loaded into the table.
6. Select **Generate Forecast**.

For example, selecting `2024-12-01` loads January through December 2024 and predicts January 2025.

The demand model needs:

- One depot ID.
- One product ID.
- Exactly 12 consecutive monthly records.
- Demand, selling price, rainfall, temperature, and opening stock for every month.

Each table row represents one month. Dates use the format `YYYY-MM-DD`, such as `2025-01-01`. The table remains editable so staff can correct recently captured operational values before forecasting.

Select **Generate Forecast** to estimate demand for the month after the final history row.

## 4. Storage Hotspot tab

Complete the depot, geographic, capacity, and weather fields, then select **Generate Recommendation**.

The result can be:

- **HIGH**: staff review is required immediately.
- **WATCH**: place the depot on a watch list and verify conditions.
- **LOW**: continue normal monitoring.

The hotspot model remains a supervised pilot. A LOW result does not prove that the depot is safe because Stage 8 showed that the model can miss real hotspots.

## 5. Distribution Efficiency tab

Complete the depot, product, stock, delivery, truck, trip, price, and weather fields.

The result can be:

- **STRONG**: expected efficiency is at least 95%.
- **ACCEPTABLE**: expected efficiency is between 90% and 95%.
- **NEEDS ATTENTION**: expected efficiency is below 90%.

The result supports planning. It does not automatically approve a delivery plan.

## 6. Buttons explained

- **Load Sample Data** fills the form with a genuine 2025 test example. Use it while learning the interface.
- **Load Previous Records** retrieves the latest 12 records ending in the selected completed month.
- **Clear Form** removes the current values.
- **Generate Forecast** or **Generate Recommendation** validates the form and calls the trained model.

If a field is empty or contains invalid text, the recommendation card explains what must be corrected.

## 7. Main GUI files

- `DecisionSupportGuiApp.java`: starts the desktop application.
- `GmbDecisionSupportFrame.java`: creates the main window and loads the models.
- `DemandForecastPanel.java`: provides the 12-month demand table.
- `MonthlyDemandHistoryService.java`: retrieves previous monthly records for the selected depot and product.
- `OperationalModelPanel.java`: creates the hotspot and efficiency forms.
- `RecommendationCard.java`: displays predictions and recommendations.
- `GuiInputParser.java`: validates numbers and required fields.
- `GuiTheme.java`: defines the system colours and fonts.

## 8. Important operating rules

- Enter values using the same units shown in the field names.
- Check that depot and product IDs are correct.
- Treat predictions as planning support, not guaranteed outcomes.
- Staff remain responsible for the final operational decision.
- Record model recommendations and actual outcomes so model performance can be monitored later.
