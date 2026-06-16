package zw.ac.msu.gmbdss.preprocessing;

/**
 * Learns a mean and standard deviation without keeping every number in memory.
 */
public final class NumericStatistics {
    private long count;
    private double mean;
    private double sumSquaredDifference;

    public void add(double value) {
        count++;
        double difference = value - mean;
        mean += difference / count;
        double updatedDifference = value - mean;
        sumSquaredDifference += difference * updatedDifference;
    }

    public long count() {
        return count;
    }

    public double mean() {
        return mean;
    }

    public double standardDeviation() {
        if (count < 2) {
            return 1.0;
        }
        double standardDeviation = Math.sqrt(sumSquaredDifference / count);
        return standardDeviation == 0.0 ? 1.0 : standardDeviation;
    }

    public double scale(double value) {
        return (value - mean()) / standardDeviation();
    }
}
