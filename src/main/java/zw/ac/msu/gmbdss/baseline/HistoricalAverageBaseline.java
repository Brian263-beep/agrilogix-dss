package zw.ac.msu.gmbdss.baseline;

import org.apache.commons.csv.CSVRecord;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Predicts a historical training average for a group such as depot-product-month.
 */
public final class HistoricalAverageBaseline {
    private final List<String> groupingColumns;
    private final Map<String, AverageValue> groupAverages = new LinkedHashMap<>();
    private final AverageValue globalAverage = new AverageValue();

    public HistoricalAverageBaseline(List<String> groupingColumns) {
        this.groupingColumns = List.copyOf(groupingColumns);
    }

    public void learn(CSVRecord row, double target) {
        groupAverages.computeIfAbsent(key(row), ignored -> new AverageValue()).add(target);
        globalAverage.add(target);
    }

    public double predict(CSVRecord row) {
        AverageValue group = groupAverages.get(key(row));
        return group == null ? globalAverage.mean() : group.mean();
    }

    public int learnedGroupCount() {
        return groupAverages.size();
    }

    private String key(CSVRecord row) {
        StringBuilder key = new StringBuilder();
        for (String column : groupingColumns) {
            if (!key.isEmpty()) {
                key.append('|');
            }
            key.append(row.get(column));
        }
        return key.toString();
    }
}
