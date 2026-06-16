package zw.ac.msu.gmbdss.baseline;

/**
 * Always predicts whichever class appeared most often in training data.
 */
public final class MajorityClassBaseline {
    private long zeroCount;
    private long oneCount;

    public void learn(int actualClass) {
        if (actualClass == 0) {
            zeroCount++;
        } else if (actualClass == 1) {
            oneCount++;
        } else {
            throw new IllegalArgumentException("Binary class must be 0 or 1.");
        }
    }

    public int predict() {
        if (zeroCount + oneCount == 0) {
            throw new IllegalStateException("The baseline has not seen training data.");
        }
        return oneCount > zeroCount ? 1 : 0;
    }

    public long zeroCount() {
        return zeroCount;
    }

    public long oneCount() {
        return oneCount;
    }
}
