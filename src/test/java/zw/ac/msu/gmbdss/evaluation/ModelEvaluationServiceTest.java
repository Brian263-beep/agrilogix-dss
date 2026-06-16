package zw.ac.msu.gmbdss.evaluation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelEvaluationServiceTest {
    @Test
    void selectsModelsUsingSavedFinalReports() throws Exception {
        List<ModelDecision> decisions = new ModelEvaluationService().evaluateAll();

        assertEquals(3, decisions.size());
        assertEquals("SELECTED", decisions.get(0).status());
        assertEquals("PILOT_WITH_HUMAN_REVIEW", decisions.get(1).status());
        assertEquals("SELECTED", decisions.get(2).status());
        assertTrue(decisions.stream().allMatch(decision -> decision.modelSizeBytes() > 0));
        assertTrue(decisions.get(0).comparisons().stream()
                .allMatch(ModelDecision.MetricComparison::improved));
        assertTrue(decisions.get(2).comparisons().stream()
                .allMatch(ModelDecision.MetricComparison::improved));
    }
}
