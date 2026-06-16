package zw.ac.msu.gmbdss.demand;

import zw.ac.msu.gmbdss.preprocessing.NumericStatistics;

/**
 * Stores feature-scaling rules learned only from historical fitting years.
 */
public final class DemandScalingModel {
    private final NumericStatistics logDemand = new NumericStatistics();
    private final NumericStatistics sellingPrice = new NumericStatistics();
    private final NumericStatistics rainfall = new NumericStatistics();
    private final NumericStatistics temperature = new NumericStatistics();
    private final NumericStatistics logOpeningStock = new NumericStatistics();

    public void learn(DemandObservation observation) {
        logDemand.add(Math.log1p(observation.demand()));
        sellingPrice.add(observation.sellingPrice());
        rainfall.add(observation.rainfall());
        temperature.add(observation.temperature());
        logOpeningStock.add(Math.log1p(observation.openingStock()));
    }

    public double scaleDemand(double demand) {
        return logDemand.scale(Math.log1p(demand));
    }

    public double unscaleDemand(double scaledDemand) {
        double logValue = scaledDemand * logDemand.standardDeviation() + logDemand.mean();
        return Math.max(0.0, Math.expm1(logValue));
    }

    public double scaleSellingPrice(double value) {
        return sellingPrice.scale(value);
    }

    public double scaleRainfall(double value) {
        return rainfall.scale(value);
    }

    public double scaleTemperature(double value) {
        return temperature.scale(value);
    }

    public double scaleOpeningStock(double value) {
        return logOpeningStock.scale(Math.log1p(value));
    }

    public NumericStatistics logDemandStatistics() {
        return logDemand;
    }

    public NumericStatistics sellingPriceStatistics() {
        return sellingPrice;
    }

    public NumericStatistics rainfallStatistics() {
        return rainfall;
    }

    public NumericStatistics temperatureStatistics() {
        return temperature;
    }

    public NumericStatistics logOpeningStockStatistics() {
        return logOpeningStock;
    }
}
