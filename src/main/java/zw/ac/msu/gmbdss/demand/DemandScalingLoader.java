package zw.ac.msu.gmbdss.demand;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import zw.ac.msu.gmbdss.config.ProjectPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/**
 * Recreates the scaling rules used by the final LSTM from historical data through 2024.
 */
public final class DemandScalingLoader {
    public DemandScalingModel load(int endYear) throws IOException {
        DemandScalingModel scaling = new DemandScalingModel();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();

        try (CSVParser parser = CSVParser.parse(
                ProjectPaths.mainDataset(), StandardCharsets.UTF_8, format)) {
            for (CSVRecord row : parser) {
                LocalDate date = LocalDate.parse(row.get("record_date"));
                if (date.getYear() > endYear) {
                    continue;
                }
                scaling.learn(new DemandObservation(
                        row.get("depot_id") + "|" + row.get("product_id"),
                        date,
                        number(row, "quantity_demanded_units"),
                        number(row, "unit_selling_price_usd"),
                        number(row, "rainfall_mm"),
                        number(row, "average_temperature_c"),
                        number(row, "opening_stock_units")));
            }
        }
        return scaling;
    }

    private double number(CSVRecord row, String column) {
        try {
            return Double.parseDouble(row.get(column));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Invalid number in '" + column + "' at CSV row "
                            + row.getRecordNumber() + ".",
                    exception);
        }
    }
}
