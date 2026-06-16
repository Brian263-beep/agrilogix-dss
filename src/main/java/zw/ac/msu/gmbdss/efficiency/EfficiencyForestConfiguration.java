package zw.ac.msu.gmbdss.efficiency;

public record EfficiencyForestConfiguration(int trees, int maximumDepth) {
    public String depthDescription() {
        return maximumDepth == 0 ? "unlimited" : Integer.toString(maximumDepth);
    }
}
