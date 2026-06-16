package zw.ac.msu.gmbdss.efficiency;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EfficiencyDatasetBuilderTest {
    @Test
    void createsChronologicalRegressionDatasets() throws Exception {
        EfficiencyDatasetBuilder.PreparedEfficiencyData data =
                new EfficiencyDatasetBuilder().prepare(
                        2023,
                        year -> year <= 2023,
                        year -> year == 2024,
                        "efficiency-test");

        assertEquals(57_024, data.training().numInstances());
        assertEquals(9_504, data.evaluation().numInstances());
        assertEquals(250, data.training().numAttributes());
        assertEquals(data.training().numAttributes() - 1, data.training().classIndex());
        assertEquals(249, data.preprocessingModel().outputColumns().size());
    }
}
