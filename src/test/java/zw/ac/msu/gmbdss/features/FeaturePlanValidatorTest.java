package zw.ac.msu.gmbdss.features;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeaturePlanValidatorTest {
    private final FeaturePlanValidator validator = new FeaturePlanValidator();

    @Test
    void allPlansUseExistingColumnsWithoutLeakageOverlap() {
        for (ModelFeaturePlan plan : FeatureCatalog.allPlans()) {
            assertDoesNotThrow(() -> validator.validate(plan));
            assertFalse(plan.selectedFeatures().contains(plan.target()));

            HashSet<String> excluded = new HashSet<>();
            plan.excludedFeatures().forEach(feature -> excluded.add(feature.column()));
            assertTrue(plan.selectedFeatures().stream().noneMatch(excluded::contains));
        }
    }

    @Test
    void directAnswerColumnsAreExcluded() {
        assertTrue(isExcluded(FeatureCatalog.storageHotspot(), "warehouse_utilization_pct"));
        assertTrue(isExcluded(FeatureCatalog.storageHotspot(), "storage_status"));
        assertTrue(isExcluded(FeatureCatalog.distributionEfficiency(), "delivery_delay_days"));
        assertTrue(isExcluded(FeatureCatalog.distributionEfficiency(), "trips_completed"));
        assertTrue(isExcluded(FeatureCatalog.demandForecasting(), "backorder_units"));
    }

    private boolean isExcluded(ModelFeaturePlan plan, String column) {
        return plan.excludedFeatures().stream()
                .anyMatch(feature -> feature.column().equals(column));
    }
}
