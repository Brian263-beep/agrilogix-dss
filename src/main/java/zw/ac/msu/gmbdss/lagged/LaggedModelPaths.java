package zw.ac.msu.gmbdss.lagged;

import java.nio.file.Path;

public final class LaggedModelPaths {
    private LaggedModelPaths() {
    }

    public static Path hotspotModel() {
        return Path.of("models", "next_month_storage_hotspot_random_forest.model")
                .toAbsolutePath()
                .normalize();
    }

    public static Path efficiencyModel() {
        return Path.of("models", "next_month_distribution_efficiency_random_forest.model")
                .toAbsolutePath()
                .normalize();
    }
}
