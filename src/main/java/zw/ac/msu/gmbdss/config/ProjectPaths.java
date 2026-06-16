package zw.ac.msu.gmbdss.config;

import java.nio.file.Path;

public final class ProjectPaths {
    public static final String DATA_DIRECTORY_PROPERTY = "gmb.data.dir";
    public static final String DEFAULT_DATA_DIRECTORY = "outputs";

    private ProjectPaths() {
    }

    public static Path dataDirectory() {
        return Path.of(System.getProperty(DATA_DIRECTORY_PROPERTY, DEFAULT_DATA_DIRECTORY))
                .toAbsolutePath()
                .normalize();
    }

    public static Path mainDataset() {
        return dataDirectory().resolve("gmb_dss_synthetic_dataset.csv");
    }

    public static Path storageDataset() {
        return dataDirectory().resolve("gmb_storage_hotspots.csv");
    }
}
