package zw.ac.msu.gmbdss.data;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Stores the facts discovered while inspecting a CSV dataset.
 */
public record DatasetSummary(
        long rowCount,
        int columnCount,
        LocalDate earliestDate,
        LocalDate latestDate,
        int depotCount,
        int productCount,
        int provinceCount,
        Map<String, Long> splitCounts,
        Map<String, Long> missingValueCounts,
        NumericSummary demand,
        NumericSummary warehouseUtilization,
        NumericSummary distributionEfficiency,
        long hotspotCount,
        List<Map.Entry<String, Long>> highestDemandProducts) {

    public double hotspotPercentage() {
        return rowCount == 0 ? 0.0 : hotspotCount * 100.0 / rowCount;
    }

    public record NumericSummary(double minimum, double maximum, double mean) {
    }
}
