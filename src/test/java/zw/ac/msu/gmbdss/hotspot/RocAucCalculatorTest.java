package zw.ac.msu.gmbdss.hotspot;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RocAucCalculatorTest {
    @Test
    void returnsOneForPerfectRanking() {
        double auc = new RocAucCalculator().calculate(List.of(
                new BinaryScore(0, 0.10),
                new BinaryScore(0, 0.20),
                new BinaryScore(1, 0.80),
                new BinaryScore(1, 0.90)));

        assertEquals(1.0, auc, 0.000001);
    }

    @Test
    void returnsUnavailableWhenOnlyOneClassExists() {
        double auc = new RocAucCalculator().calculate(List.of(
                new BinaryScore(0, 0.10),
                new BinaryScore(0, 0.20)));

        assertTrue(Double.isNaN(auc));
    }
}
