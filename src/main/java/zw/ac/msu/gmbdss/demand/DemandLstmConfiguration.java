package zw.ac.msu.gmbdss.demand;

public record DemandLstmConfiguration(
        int hiddenUnits,
        int epochs,
        int batchSize,
        double learningRate) {
}
