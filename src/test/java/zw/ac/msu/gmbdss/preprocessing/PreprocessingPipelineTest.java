package zw.ac.msu.gmbdss.preprocessing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import zw.ac.msu.gmbdss.features.ModelFeaturePlan;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreprocessingPipelineTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void learnsRulesFromTrainingRowsOnly() throws Exception {
        Path dataset = temporaryDirectory.resolve("small_dataset.csv");
        Files.writeString(dataset, """
                year,month,province,dataset_split,target
                2020,1,A,train,10
                2022,2,B,train,20
                2024,3,C,validation,30
                2025,,A,test,40
                """);

        ModelFeaturePlan plan = new ModelFeaturePlan(
                "Learning Example",
                "Test the preprocessing rules.",
                dataset,
                "target",
                List.of("year", "month", "province"),
                List.of());

        PreprocessingResult result = new PreprocessingPipeline().fitAndTransform(plan);

        assertEquals(2, result.splitCounts().get("train"));
        assertEquals(1, result.splitCounts().get("validation"));
        assertEquals(1, result.splitCounts().get("test"));
        assertEquals(9, result.model().outputColumns().size());
        assertEquals(1, result.missingInputValues());
        assertEquals(2, result.unknownCategoryValues());
        assertTrue(result.largestAbsoluteTrainingMean() < 0.000000001);

        List<String> provinceCategories = result.model().categoryValues().get("province");
        assertFalse(provinceCategories.contains("C"));
        assertTrue(provinceCategories.contains(PreprocessingModel.UNKNOWN_CATEGORY));
    }
}
