package zw.ac.msu.gmbdss.service;

public record HotspotPredictionResult(
        String depotId,
        double hotspotProbability,
        String riskLevel,
        boolean humanReviewRequired,
        String recommendation) {
}
