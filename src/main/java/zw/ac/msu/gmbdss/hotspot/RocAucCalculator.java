package zw.ac.msu.gmbdss.hotspot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Calculates ROC-AUC from hotspot probabilities, including tied probabilities.
 */
public final class RocAucCalculator {
    public double calculate(List<BinaryScore> scores) {
        List<BinaryScore> sorted = new ArrayList<>(scores);
        sorted.sort(Comparator.comparingDouble(BinaryScore::hotspotProbability));

        long positives = sorted.stream().filter(score -> score.actual() == 1).count();
        long negatives = sorted.size() - positives;
        if (positives == 0 || negatives == 0) {
            return Double.NaN;
        }

        double positiveRankSum = 0.0;
        int start = 0;
        while (start < sorted.size()) {
            int end = start + 1;
            while (end < sorted.size()
                    && Double.compare(
                    sorted.get(start).hotspotProbability(),
                    sorted.get(end).hotspotProbability()) == 0) {
                end++;
            }
            double averageRank = ((start + 1) + end) / 2.0;
            for (int index = start; index < end; index++) {
                if (sorted.get(index).actual() == 1) {
                    positiveRankSum += averageRank;
                }
            }
            start = end;
        }

        return (positiveRankSum - positives * (positives + 1) / 2.0)
                / (positives * negatives);
    }
}
