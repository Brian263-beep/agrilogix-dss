package zw.ac.msu.gmbdss.hotspot;

import zw.ac.msu.gmbdss.baseline.ClassificationMetrics;

public record HotspotEvaluation(
        ClassificationMetrics metrics,
        double rocAuc,
        double threshold) {
}
