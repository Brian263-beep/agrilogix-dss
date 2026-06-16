package zw.ac.msu.gmbdss.data;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.math3.stat.descriptive.SummaryStatistics;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads the dataset and produces descriptive information without changing it.
 */
public final class DatasetInspector {
    private static final String DATE_COLUMN = "record_date";
    private static final String DEMAND_COLUMN = "quantity_demanded_units";
    private static final String UTILIZATION_COLUMN = "warehouse_utilization_pct";
    private static final String EFFICIENCY_COLUMN = "distribution_efficiency_pct";
    private static final String HOTSPOT_COLUMN = "storage_hotspot_label";

    public DatasetSummary inspect(Path csvPath) throws IOException {
        if (!Files.isRegularFile(csvPath)) {
            throw new IllegalArgumentException("CSV file was not found: " + csvPath);
        }

        Set<String> depots = new HashSet<>();
        Set<String> products = new HashSet<>();
        Set<String> provinces = new HashSet<>();
        Map<String, Long> splitCounts = new LinkedHashMap<>();
        Map<String, Long> missingCounts = new LinkedHashMap<>();
        Map<String, Long> demandByProduct = new HashMap<>();
        SummaryStatistics demandStats = new SummaryStatistics();
        SummaryStatistics utilizationStats = new SummaryStatistics();
        SummaryStatistics efficiencyStats = new SummaryStatistics();

        long rowCount = 0;
        long hotspotCount = 0;
        int columnCount;
        LocalDate earliestDate = null;
        LocalDate latestDate = null;

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get();

        try (CSVParser parser = CSVParser.parse(csvPath, StandardCharsets.UTF_8, format)) {
            List<String> headers = parser.getHeaderNames();
            columnCount = headers.size();
            headers.forEach(header -> missingCounts.put(header, 0L));

            for (CSVRecord row : parser) {
                rowCount++;
                countMissingValues(row, headers, missingCounts);

                LocalDate observationDate = LocalDate.parse(row.get(DATE_COLUMN));
                earliestDate = earlierOf(earliestDate, observationDate);
                latestDate = laterOf(latestDate, observationDate);

                depots.add(row.get("depot_id"));
                products.add(row.get("product_id"));
                provinces.add(row.get("province"));
                splitCounts.merge(row.get("dataset_split"), 1L, Long::sum);

                double demand = parseNumber(row, DEMAND_COLUMN);
                demandStats.addValue(demand);
                utilizationStats.addValue(parseNumber(row, UTILIZATION_COLUMN));
                efficiencyStats.addValue(parseNumber(row, EFFICIENCY_COLUMN));
                demandByProduct.merge(row.get("product_name"), Math.round(demand), Long::sum);

                if ("1".equals(row.get(HOTSPOT_COLUMN))) {
                    hotspotCount++;
                }
            }
        }

        return new DatasetSummary(
                rowCount,
                columnCount,
                earliestDate,
                latestDate,
                depots.size(),
                products.size(),
                provinces.size(),
                Map.copyOf(splitCounts),
                Map.copyOf(missingCounts),
                summarize(demandStats),
                summarize(utilizationStats),
                summarize(efficiencyStats),
                hotspotCount,
                topFive(demandByProduct));
    }

    private void countMissingValues(
            CSVRecord row,
            List<String> headers,
            Map<String, Long> missingCounts) {
        for (String header : headers) {
            if (row.get(header).isBlank()) {
                missingCounts.merge(header, 1L, Long::sum);
            }
        }
    }

    private double parseNumber(CSVRecord row, String column) {
        String value = row.get(column);
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Expected a number in column '" + column + "' at CSV row "
                            + row.getRecordNumber() + ", but found '" + value + "'.",
                    exception);
        }
    }

    private LocalDate earlierOf(LocalDate current, LocalDate candidate) {
        return current == null || candidate.isBefore(current) ? candidate : current;
    }

    private LocalDate laterOf(LocalDate current, LocalDate candidate) {
        return current == null || candidate.isAfter(current) ? candidate : current;
    }

    private DatasetSummary.NumericSummary summarize(SummaryStatistics statistics) {
        return new DatasetSummary.NumericSummary(
                statistics.getMin(),
                statistics.getMax(),
                statistics.getMean());
    }

    private List<Map.Entry<String, Long>> topFive(Map<String, Long> totals) {
        List<Map.Entry<String, Long>> sorted = new ArrayList<>(totals.entrySet());
        sorted.sort(Map.Entry.<String, Long>comparingByValue().reversed());
        return List.copyOf(sorted.subList(0, Math.min(5, sorted.size())));
    }
}
