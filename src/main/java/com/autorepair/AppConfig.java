package com.autorepair;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Application configuration. Data directory is read from:
 * 1. System property: -Dvehicle.repair.data.dir=C:\VehicleRepairData
 * 2. application.properties: vehicle.repair.data.dir=C:/VehicleRepairData
 * 3. Default: ./VehicleRepairData (relative to working directory)
 */
public final class AppConfig {

    private static final String DEFAULT_DATA_DIR = "VehicleRepairData";
    private static final String PROP_DATA_DIR = "vehicle.repair.data.dir";

    private static volatile Path dataDir;

    private AppConfig() {}

    public static Path getDataDirectory() {
        if (dataDir == null) {
            synchronized (AppConfig.class) {
                if (dataDir == null) {
                    String value = System.getProperty(PROP_DATA_DIR);
                    if (value == null || value.isBlank()) {
                        value = loadFromApplicationProperties(PROP_DATA_DIR);
                    }
                    dataDir = value != null && !value.isBlank()
                            ? Paths.get(value.trim())
                            : Paths.get(System.getProperty("user.dir"), DEFAULT_DATA_DIR);
                }
            }
        }
        return dataDir;
    }

    private static String loadFromApplicationProperties(String key) {
        try (InputStream in = AppConfig.class.getResourceAsStream("/application.properties")) {
            if (in == null) return null;
            Properties p = new Properties();
            p.load(in);
            return p.getProperty(key);
        } catch (IOException e) {
            return null;
        }
    }

    public static void setDataDirectory(Path path) {
        dataDir = path != null ? path : getDataDirectory();
    }
}
