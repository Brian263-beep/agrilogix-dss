package zw.ac.msu.gmbdss.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import zw.ac.msu.gmbdss.config.ProjectPaths;
import zw.ac.msu.gmbdss.demand.DemandSequenceBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Retrieves the monthly history needed for a one-month-ahead LSTM forecast.
 */
public final class MonthlyDemandHistoryService {
    public DemandForecastRequest loadPreviousMonths(
            String depotId,
            String productId,
            LocalDate latestCompletedMonth) throws IOException {
        requireText(depotId, "Depot ID");
        requireText(productId, "Product ID");
        if (latestCompletedMonth == null) {
            throw new IllegalArgumentException("Latest completed month is required.");
        }

        List<DemandHistoryPoint> matching = new ArrayList<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();
        try (CSVParser parser = CSVParser.parse(
                ProjectPaths.mainDataset(), StandardCharsets.UTF_8, format)) {
            for (CSVRecord row : parser) {
                LocalDate date = LocalDate.parse(row.get("record_date"));
                if (depotId.equalsIgnoreCase(row.get("depot_id"))
                        && productId.equalsIgnoreCase(row.get("product_id"))
                        && !date.isAfter(latestCompletedMonth)) {
                    matching.add(new DemandHistoryPoint(
                            date,
                            number(row, "quantity_demanded_units"),
                            number(row, "unit_selling_price_usd"),
                            number(row, "rainfall_mm"),
                            number(row, "average_temperature_c"),
                            number(row, "opening_stock_units")));
                }
            }
        }

        matching.sort(Comparator.comparing(DemandHistoryPoint::date));
        if (matching.isEmpty()
                || !matching.get(matching.size() - 1).date().equals(latestCompletedMonth)) {
            throw new IllegalArgumentException(
                    "No record was found for " + depotId + ", " + productId
                            + " in " + latestCompletedMonth + ".");
        }
        if (matching.size() < DemandSequenceBuilder.LOOKBACK_MONTHS) {
            throw new IllegalArgumentException(
                    "At least 12 monthly records are required before "
                            + latestCompletedMonth.plusMonths(1) + " can be forecast.");
        }

        List<DemandHistoryPoint> history = List.copyOf(matching.subList(
                matching.size() - DemandSequenceBuilder.LOOKBACK_MONTHS,
                matching.size()));
        verifyConsecutive(history);
        return new DemandForecastRequest(depotId, productId, history);
    }

    public List<DemandHistoryPoint> loadMonthsBefore(
            String depotId,
            String productId,
            LocalDate monthNotIncluded,
            int requiredMonths) throws IOException {
        requireText(depotId, "Depot ID");
        requireText(productId, "Product ID");
        if (monthNotIncluded == null) {
            throw new IllegalArgumentException("Observation month is required.");
        }
        if (requiredMonths < 1) {
            throw new IllegalArgumentException("At least one historical month is required.");
        }

        List<DemandHistoryPoint> matching = loadMatching(
                depotId, productId, date -> date.isBefore(monthNotIncluded));
        if (matching.size() < requiredMonths) {
            throw new IllegalArgumentException(
                    "Only " + matching.size() + " earlier monthly records were found; "
                            + requiredMonths + " are required.");
        }
        List<DemandHistoryPoint> selected = List.copyOf(matching.subList(
                matching.size() - requiredMonths, matching.size()));
        verifyConsecutive(selected);
        LocalDate expectedLast = monthNotIncluded.minusMonths(1);
        if (!selected.get(selected.size() - 1).date().equals(expectedLast)) {
            throw new IllegalArgumentException(
                    "The stored monthly history is missing " + expectedLast + ".");
        }
        return selected;
    }

    private List<DemandHistoryPoint> loadMatching(
            String depotId,
            String productId,
            java.util.function.Predicate<LocalDate> dateSelector) throws IOException {
        List<DemandHistoryPoint> matching = new ArrayList<>();
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();
        try (CSVParser parser = CSVParser.parse(
                ProjectPaths.mainDataset(), StandardCharsets.UTF_8, format)) {
            for (CSVRecord row : parser) {
                LocalDate date = LocalDate.parse(row.get("record_date"));
                if (depotId.equalsIgnoreCase(row.get("depot_id"))
                        && productId.equalsIgnoreCase(row.get("product_id"))
                        && dateSelector.test(date)) {
                    matching.add(new DemandHistoryPoint(
                            date,
                            number(row, "quantity_demanded_units"),
                            number(row, "unit_selling_price_usd"),
                            number(row, "rainfall_mm"),
                            number(row, "average_temperature_c"),
                            number(row, "opening_stock_units")));
                }
            }
        }
        matching.sort(Comparator.comparing(DemandHistoryPoint::date));
        return matching;
    }

    private void verifyConsecutive(List<DemandHistoryPoint> history) {
        LocalDate expected = history.get(0).date();
        for (DemandHistoryPoint point : history) {
            if (!point.date().equals(expected)) {
                throw new IllegalArgumentException(
                        "Monthly history is incomplete. The record for " + expected + " is missing.");
            }
            expected = expected.plusMonths(1);
        }
    }

    private void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required.");
        }
    }

    private double number(CSVRecord row, String column) {
        try {
            return Double.parseDouble(row.get(column));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Invalid " + column + " at CSV row " + row.getRecordNumber() + ".",
                    exception);
        }
    }
}
