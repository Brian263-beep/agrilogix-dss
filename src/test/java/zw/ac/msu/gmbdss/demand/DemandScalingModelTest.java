package zw.ac.msu.gmbdss.demand;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DemandScalingModelTest {
    @Test
    void scalesAndRestoresDemand() {
        DemandScalingModel scaling = new DemandScalingModel();
        scaling.learn(observation(100));
        scaling.learn(observation(200));
        scaling.learn(observation(400));

        double original = 250.0;
        double restored = scaling.unscaleDemand(scaling.scaleDemand(original));

        assertEquals(original, restored, 0.000001);
    }

    private DemandObservation observation(double demand) {
        return new DemandObservation(
                "DPT-001|PRODUCT",
                LocalDate.of(2020, 1, 1),
                demand,
                40.0,
                100.0,
                25.0,
                300.0);
    }
}
