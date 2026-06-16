package zw.ac.msu.gmbdss.hotspot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HotspotDatasetBuilderTest {
    @Test
    void createsChronologicalWekaDataWithBalancedWeights() throws Exception {
        HotspotDatasetBuilder.PreparedHotspotData data = new HotspotDatasetBuilder().prepare(
                2022,
                year -> year <= 2022,
                year -> year == 2023,
                "test-hotspot-data");

        assertEquals(3_960, data.training().numInstances());
        assertEquals(792, data.evaluation().numInstances());
        assertEquals(197, data.training().numAttributes());
        assertEquals(data.training().numAttributes() - 1, data.training().classIndex());
        assertTrue(data.hotspotWeight() > 1.0);
    }
}
