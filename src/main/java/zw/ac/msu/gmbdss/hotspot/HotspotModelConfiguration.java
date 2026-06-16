package zw.ac.msu.gmbdss.hotspot;

public record HotspotModelConfiguration(
        int trees,
        int maximumDepth,
        double probabilityThreshold) {

    public String depthDescription() {
        return maximumDepth == 0 ? "unlimited" : Integer.toString(maximumDepth);
    }
}
