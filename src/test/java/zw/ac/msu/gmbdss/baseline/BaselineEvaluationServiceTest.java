package zw.ac.msu.gmbdss.baseline;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaselineEvaluationServiceTest {
    private final BaselineEvaluationService service = new BaselineEvaluationService();

    @Test
    void evaluatesRealChronologicalSplits() throws Exception {
        RegressionBaselineResult demand = service.evaluateDemand();
        ClassificationBaselineResult hotspot = service.evaluateStorageHotspot();
        RegressionBaselineResult efficiency = service.evaluateDistributionEfficiency();

        assertEquals(9_504, demand.metricsBySplit().get("validation").observations());
        assertEquals(9_504, demand.metricsBySplit().get("test").observations());
        assertEquals(792, hotspot.metricsBySplit().get("validation").observations());
        assertEquals(792, hotspot.metricsBySplit().get("test").observations());
        assertEquals(9_504, efficiency.metricsBySplit().get("validation").observations());
        assertEquals(9_504, efficiency.metricsBySplit().get("test").observations());
        assertEquals(0, hotspot.predictedClass());
        assertEquals(0.0, hotspot.metricsBySplit().get("test").recall(), 0.000001);
        assertTrue(demand.metricsBySplit().get("test").mae() > 0.0);
        assertTrue(efficiency.metricsBySplit().get("test").mae() > 0.0);
    }
}
