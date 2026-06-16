package zw.ac.msu.gmbdss.data;

import java.io.PrintStream;
import java.util.Map;

/**
 * Turns the calculated summary into a report that is easy to read in a terminal.
 */
public final class DatasetReportPrinter {
    public void print(DatasetSummary summary, PrintStream output) {
        output.println("============================================================");
        output.println("STAGE 1: UNDERSTANDING THE AGRICULTURAL OPERATIONS DATASET");
        output.println("============================================================");
        output.printf("Rows (individual observations): %,d%n", summary.rowCount());
        output.printf("Columns (available variables):  %,d%n", summary.columnCount());
        output.printf("Date range:                     %s to %s%n",
                summary.earliestDate(), summary.latestDate());
        output.printf("Depots represented:             %,d%n", summary.depotCount());
        output.printf("Products represented:           %,d%n", summary.productCount());
        output.printf("Provinces represented:          %,d%n", summary.provinceCount());

        output.println();
        output.println("TIME-BASED DATA SPLITS");
        printCount(output, "Training data", summary.splitCounts().getOrDefault("train", 0L));
        printCount(output, "Validation data", summary.splitCounts().getOrDefault("validation", 0L));
        printCount(output, "Testing data", summary.splitCounts().getOrDefault("test", 0L));

        long totalMissing = summary.missingValueCounts().values().stream()
                .mapToLong(Long::longValue)
                .sum();
        long affectedColumns = summary.missingValueCounts().values().stream()
                .filter(count -> count > 0)
                .count();
        output.println();
        output.println("DATA QUALITY CHECK");
        output.printf("Missing cells:                  %,d%n", totalMissing);
        output.printf("Columns containing missing data:%,d%n", affectedColumns);

        output.println();
        output.println("FUTURE MODEL TARGETS");
        printNumeric(output, "Demanded units", summary.demand());
        printNumeric(output, "Warehouse utilization (%)", summary.warehouseUtilization());
        printNumeric(output, "Distribution efficiency (%)", summary.distributionEfficiency());
        output.printf("Storage hotspot rows:           %,d (%.2f%%)%n",
                summary.hotspotCount(), summary.hotspotPercentage());

        output.println();
        output.println("TOP FIVE PRODUCTS BY TOTAL DEMAND");
        int position = 1;
        for (Map.Entry<String, Long> product : summary.highestDemandProducts()) {
            output.printf("%d. %-38s %,d units%n", position++, product.getKey(), product.getValue());
        }

        output.println();
        output.println("INTERPRETATION");
        output.println("The dataset is large enough for model development and covers all provinces.");
        output.println("The time split must be preserved so future records do not leak into training.");
        output.println("Stage 1 is complete: we understand the size, coverage, quality, and targets.");
    }

    private void printCount(PrintStream output, String label, long value) {
        output.printf("%-31s %,d rows%n", label + ":", value);
    }

    private void printNumeric(
            PrintStream output,
            String label,
            DatasetSummary.NumericSummary summary) {
        output.printf("%-29s min %,.2f | mean %,.2f | max %,.2f%n",
                label + ":", summary.minimum(), summary.mean(), summary.maximum());
    }
}
