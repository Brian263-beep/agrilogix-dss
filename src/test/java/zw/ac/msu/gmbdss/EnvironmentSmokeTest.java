package zw.ac.msu.gmbdss;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;
import weka.classifiers.trees.RandomForest;
import zw.ac.msu.gmbdss.config.ProjectPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("environment")
class EnvironmentSmokeTest {
    @Test
    void datasetsAreAvailableAndHaveExpectedSizes() throws Exception {
        assertTrue(Files.isRegularFile(ProjectPaths.mainDataset()));
        assertTrue(Files.isRegularFile(ProjectPaths.storageDataset()));

        try (CSVParser parser = CSVParser.parse(
                ProjectPaths.mainDataset(),
                StandardCharsets.UTF_8,
                CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get())) {
            assertEquals(76_032, parser.stream().count());
        }

        try (CSVParser parser = CSVParser.parse(
                ProjectPaths.storageDataset(),
                StandardCharsets.UTF_8,
                CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get())) {
            assertEquals(6_336, parser.stream().count());
        }
    }

    @Test
    void machineLearningLibrariesCanBeInitialized() {
        RandomForest randomForest = new RandomForest();
        INDArray matrix = Nd4j.create(new double[][]{{1.0, 2.0}, {3.0, 4.0}});

        assertNotNull(randomForest);
        assertEquals(10.0, matrix.sumNumber().doubleValue(), 0.0001);
    }
}
