package zw.ac.msu.gmbdss.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import zw.ac.msu.gmbdss.config.ProjectPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Expands one monthly test record into 25 daily learning rows for the GUI demonstration.
 */
public final class DailyOperationsSampleService {
    public NextMonthPredictionRequest loadSample() throws IOException {
        CSVRecord selected = null;
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader().setSkipHeaderRecord(true).setTrim(true).get();
        try (CSVParser parser = CSVParser.parse(
                ProjectPaths.mainDataset(), StandardCharsets.UTF_8, format)) {
            for (CSVRecord row : parser) {
                if ("2025-12-01".equals(row.get("record_date"))
                        && "DPT-001".equals(row.get("depot_id"))
                        && "FERT-AN50".equals(row.get("product_id"))) {
                    selected = row;
                    break;
                }
            }
        }
        if (selected == null) {
            throw new IllegalStateException("The 25-day demonstration source record was not found.");
        }

        LocalDate month = LocalDate.parse(selected.get("record_date"));
        double monthlyDemand = number(selected, "quantity_demanded_units");
        double monthlyRainfall = number(selected, "rainfall_mm");
        double opening = number(selected, "opening_stock_units");
        double closing = number(selected, "closing_stock_units");
        double monthlyTrips = number(selected, "trips_planned");
        List<DailyOperationalRecord> records = new ArrayList<>();
        for (int day = 1; day <= DailyOperationsAggregator.REQUIRED_DAYS; day++) {
            double progress = (day - 1.0) / (DailyOperationsAggregator.REQUIRED_DAYS - 1.0);
            records.add(new DailyOperationalRecord(
                    month.withDayOfMonth(day),
                    monthlyDemand / DailyOperationsAggregator.REQUIRED_DAYS,
                    number(selected, "unit_selling_price_usd"),
                    monthlyRainfall / DailyOperationsAggregator.REQUIRED_DAYS,
                    number(selected, "average_temperature_c"),
                    opening + (closing - opening) * progress,
                    number(selected, "planned_delivery_days"),
                    number(selected, "truck_capacity_tonnes"),
                    monthlyTrips / DailyOperationsAggregator.REQUIRED_DAYS,
                    number(selected, "fuel_price_usd_litre")));
        }
        return new NextMonthPredictionRequest(
                selected.get("depot_id"), selected.get("product_id"), records);
    }

    private double number(CSVRecord row, String column) {
        return Double.parseDouble(row.get(column));
    }
}
