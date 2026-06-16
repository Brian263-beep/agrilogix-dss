package zw.ac.msu.gmbdss.demand;

import java.time.LocalDate;

record DemandObservation(
        String seriesId,
        LocalDate date,
        double demand,
        double sellingPrice,
        double rainfall,
        double temperature,
        double openingStock) {
}
