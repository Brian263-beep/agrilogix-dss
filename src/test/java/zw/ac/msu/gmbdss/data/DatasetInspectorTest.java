package zw.ac.msu.gmbdss.data;

import org.junit.jupiter.api.Test;
import zw.ac.msu.gmbdss.config.ProjectPaths;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatasetInspectorTest {
    @Test
    void summarizesTheMainDataset() throws Exception {
        DatasetSummary summary = new DatasetInspector().inspect(ProjectPaths.mainDataset());

        assertEquals(76_032, summary.rowCount());
        assertEquals(55, summary.columnCount());
        assertEquals(66, summary.depotCount());
        assertEquals(12, summary.productCount());
        assertEquals(10, summary.provinceCount());
        assertEquals(57_024, summary.splitCounts().get("train"));
        assertEquals(9_504, summary.splitCounts().get("validation"));
        assertEquals(9_504, summary.splitCounts().get("test"));
        assertEquals(0, summary.missingValueCounts().values().stream()
                .mapToLong(Long::longValue)
                .sum());
        assertTrue(summary.hotspotCount() > 0);
        assertEquals(5, summary.highestDemandProducts().size());
    }
}
