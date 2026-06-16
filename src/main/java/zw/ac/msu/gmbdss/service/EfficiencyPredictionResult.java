package zw.ac.msu.gmbdss.service;

public record EfficiencyPredictionResult(
        String depotId,
        String productId,
        double predictedEfficiencyPercent,
        String performanceBand,
        String recommendation) {
}
