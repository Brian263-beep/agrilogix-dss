package zw.ac.msu.gmbdss.baseline;

final class AverageValue {
    private long count;
    private double sum;

    void add(double value) {
        count++;
        sum += value;
    }

    double mean() {
        if (count == 0) {
            throw new IllegalStateException("Cannot calculate an average without values.");
        }
        return sum / count;
    }
}
