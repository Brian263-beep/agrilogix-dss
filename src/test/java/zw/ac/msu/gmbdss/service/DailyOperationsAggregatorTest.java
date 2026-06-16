package zw.ac.msu.gmbdss.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DailyOperationsAggregatorTest {
    private final DailyOperationsAggregator aggregator = new DailyOperationsAggregator();

    @Test
    void validatesAndAggregatesExactlyTwentyFiveDailyRecords() {
        MonthlyOperationalSummary summary = aggregator.aggregate(records());

        assertEquals(2500.0, summary.totalDemandUnits(), 0.0001);
        assertEquals(125.0, summary.totalRainfallMm(), 0.0001);
        assertEquals(50.0, summary.openingStockUnits(), 0.0001);
        assertEquals(74.0, summary.closingAvailableStockUnits(), 0.0001);
        assertEquals(25.0, summary.totalTripsPlanned(), 0.0001);
    }

    @Test
    void rejectsMissingDuplicateAndOutOfRangeEntries() {
        assertThrows(IllegalArgumentException.class,
                () -> aggregator.aggregate(records().subList(0, 24)));

        List<DailyOperationalRecord> duplicate = new ArrayList<>(records());
        duplicate.set(24, duplicate.get(0));
        assertThrows(IllegalArgumentException.class, () -> aggregator.aggregate(duplicate));

        List<DailyOperationalRecord> invalid = new ArrayList<>(records());
        DailyOperationalRecord original = invalid.get(5);
        invalid.set(5, new DailyOperationalRecord(
                original.date(), original.demandUnits(), -1.0, original.rainfallMm(),
                original.averageTemperatureC(), original.availableStockUnits(),
                original.plannedDeliveryDays(), original.truckCapacityTonnes(),
                original.tripsPlanned(), original.fuelPriceUsdLitre()));
        assertThrows(IllegalArgumentException.class, () -> aggregator.aggregate(invalid));
    }

    private List<DailyOperationalRecord> records() {
        List<DailyOperationalRecord> records = new ArrayList<>();
        for (int day = 1; day <= 25; day++) {
            records.add(new DailyOperationalRecord(
                    LocalDate.of(2025, 12, day),
                    100.0, 45.0, 5.0, 24.0, 49.0 + day,
                    10.0, 30.0, 1.0, 1.60));
        }
        return records;
    }
}
