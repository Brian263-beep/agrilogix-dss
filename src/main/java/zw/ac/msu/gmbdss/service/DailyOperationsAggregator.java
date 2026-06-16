package zw.ac.msu.gmbdss.service;

import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class DailyOperationsAggregator {
    public static final int REQUIRED_DAYS = 25;

    public MonthlyOperationalSummary aggregate(List<DailyOperationalRecord> records) {
        if (records == null || records.size() != REQUIRED_DAYS) {
            throw new IllegalArgumentException("Exactly 25 daily records are required.");
        }
        List<DailyOperationalRecord> sorted = records.stream()
                .sorted(Comparator.comparing(DailyOperationalRecord::date))
                .toList();
        if (sorted.get(0).date() == null) {
            throw new IllegalArgumentException("Every daily record requires a date.");
        }

        YearMonth month = YearMonth.from(sorted.get(0).date());
        Set<java.time.LocalDate> dates = new HashSet<>();
        double demand = 0.0;
        double price = 0.0;
        double rainfall = 0.0;
        double temperature = 0.0;
        double deliveryDays = 0.0;
        double truckCapacity = 0.0;
        double trips = 0.0;
        double fuelPrice = 0.0;

        for (int index = 0; index < sorted.size(); index++) {
            DailyOperationalRecord record = sorted.get(index);
            int displayRow = index + 1;
            if (record.date() == null) {
                throw new IllegalArgumentException("Daily row " + displayRow + " requires a date.");
            }
            if (!YearMonth.from(record.date()).equals(month)) {
                throw new IllegalArgumentException("All 25 daily records must belong to the same month.");
            }
            if (!dates.add(record.date())) {
                throw new IllegalArgumentException("Duplicate daily date: " + record.date() + ".");
            }
            nonNegative(record.demandUnits(), "Demand units", displayRow);
            range(record.sellingPriceUsd(), 0.01, 10_000.0, "Selling price", displayRow);
            range(record.rainfallMm(), 0.0, 1_000.0, "Rainfall", displayRow);
            range(record.averageTemperatureC(), -10.0, 55.0, "Temperature", displayRow);
            nonNegative(record.availableStockUnits(), "Available stock", displayRow);
            range(record.plannedDeliveryDays(), 0.0, 90.0, "Planned delivery days", displayRow);
            range(record.truckCapacityTonnes(), 0.1, 200.0, "Truck capacity", displayRow);
            range(record.tripsPlanned(), 0.0, 1_000.0, "Trips planned", displayRow);
            range(record.fuelPriceUsdLitre(), 0.01, 20.0, "Fuel price", displayRow);

            demand += record.demandUnits();
            price += record.sellingPriceUsd();
            rainfall += record.rainfallMm();
            temperature += record.averageTemperatureC();
            deliveryDays += record.plannedDeliveryDays();
            truckCapacity += record.truckCapacityTonnes();
            trips += record.tripsPlanned();
            fuelPrice += record.fuelPriceUsdLitre();
        }

        return new MonthlyOperationalSummary(
                month,
                demand,
                price / REQUIRED_DAYS,
                rainfall,
                temperature / REQUIRED_DAYS,
                sorted.get(0).availableStockUnits(),
                sorted.get(sorted.size() - 1).availableStockUnits(),
                deliveryDays / REQUIRED_DAYS,
                truckCapacity / REQUIRED_DAYS,
                trips,
                fuelPrice / REQUIRED_DAYS);
    }

    private void nonNegative(double value, String field, int row) {
        range(value, 0.0, Double.MAX_VALUE, field, row);
    }

    private void range(double value, double minimum, double maximum, String field, int row) {
        if (!Double.isFinite(value) || value < minimum || value > maximum) {
            throw new IllegalArgumentException(
                    field + " in daily row " + row + " must be between "
                            + minimum + " and " + maximum + ".");
        }
    }
}
