package com.diu.portal.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Locale;
import java.util.Properties;

/**
 * Central environment, external override, storage path, single-instance locking,
 * and startup readiness configuration for Development and Production desktop runs.
 */
public final class AppConfig {

    public static final String APP_NAME = "University Portal";
    public static final String APP_FOLDER_NAME = "UniversityPortal";
    public static final String APP_VERSION = "1.0.0";

    private static final String DEV_PROFILE = "/com/diu/portal/config/portal-dev.properties";
    private static final String PROD_PROFILE = "/com/diu/portal/config/portal-prod.properties";

    private static final Object LOCK_MONITOR = new Object();
    private static FileChannel lockChannel;
    private static FileLock instanceLock;
    private static volatile boolean shutdownHookRegistered = false;

    private AppConfig() {
    }

    /**
     * Immutable startup verification result evaluated on a background task before Login loads.
     */
    public static final class ReadinessReport {
        private final boolean ready;
        private final boolean lockedByOtherInstance;
        private final String errorTitle;
        private final String message;
        private final String dataDirectory;
        private final String apiBaseUrl;

        public ReadinessReport(boolean ready, boolean lockedByOtherInstance,
                               String errorTitle, String message,
                               String dataDirectory, String apiBaseUrl) {
            this.ready = ready;
            this.lockedByOtherInstance = lockedByOtherInstance;
            this.errorTitle = errorTitle;
            this.message = message;
            this.dataDirectory = dataDirectory;
            this.apiBaseUrl = apiBaseUrl;
        }

        public boolean isReady() {
            return ready;
        }

        public boolean isLockedByOtherInstance() {
            return lockedByOtherInstance;
        }

        public String getErrorTitle() {
            return errorTitle;
        }

        public String getMessage() {
            return message;
        }

        public String getDataDirectory() {
            return dataDirectory;
        }

        public String getApiBaseUrl() {
            return apiBaseUrl;
        }
    }

    /**
     * Resolves whether the application is running in Production (installed/packaged) or Development mode.
     */
    public static boolean isProductionMode() {
        String explicit = System.getProperty("portal.env");
        if (explicit != null && !explicit.trim().isEmpty()) {
            String v = explicit.trim().toLowerCase(Locale.ROOT);
            if ("prod".equals(v) || "production".equals(v)) return true;
            if ("dev".equals(v) || "development".equals(v)) return false;
        }
        String envVar = System.getenv("UNIVERSITY_PORTAL_ENV");
        if (envVar != null && !envVar.trim().isEmpty()) {
            String v = envVar.trim().toLowerCase(Locale.ROOT);
            if ("prod".equals(v) || "production".equals(v)) return true;
            if ("dev".equals(v) || "development".equals(v)) return false;
        }
        if (System.getProperty("jpackage.app-path") != null) {
            return true;
        }
        // Running inside repo root with source tree defaults cleanly to dev workspace
        return !new File("src" + File.separator + "com" + File.separator + "diu" + File.separator + "portal" + File.separator + "Main.java").exists();
    }

    /**
     * Base writable per-user application root on Windows (%LOCALAPPDATA%\UniversityPortal).
     */
    public static Path getUserAppRoot() {
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData == null || localAppData.trim().isEmpty()) {
            String home = System.getProperty("user.home", ".");
            localAppData = Paths.get(home, "AppData", "Local").toString();
        }
        return Paths.get(localAppData, APP_FOLDER_NAME);
    }

    public static Path getExternalConfigFile() {
        String customConfig = System.getProperty("portal.config.file");
        if (customConfig != null && !customConfig.trim().isEmpty()) {
            return Paths.get(customConfig.trim());
        }
        String envConfig = System.getenv("UNIVERSITY_PORTAL_CONFIG");
        if (envConfig != null && !envConfig.trim().isEmpty()) {
            return Paths.get(envConfig.trim());
        }
        return getUserAppRoot().resolve("config").resolve("portal.properties");
    }

    /**
     * Loads bundled profile defaults merged with any external IT override config file.
     */
    public static Properties loadProperties() {
        Properties props = new Properties();
        String resource = isProductionMode() ? PROD_PROFILE : DEV_PROFILE;
        try (InputStream is = AppConfig.class.getResourceAsStream(resource)) {
            if (is != null) {
                props.load(is);
            }
        } catch (IOException ignored) {
        }

        if (isProductionMode() || hasExplicitConfigOverride()) {
            Path external = getExternalConfigFile();
            if (Files.isRegularFile(external)) {
                try (InputStream fis = new FileInputStream(external.toFile())) {
                    props.load(fis);
                } catch (IOException ignored) {
                }
            }
        }
        return props;
    }

    private static boolean hasExplicitConfigOverride() {
        String prop = System.getProperty("portal.config.file");
        String env = System.getenv("UNIVERSITY_PORTAL_CONFIG");
        return (prop != null && !prop.trim().isEmpty()) || (env != null && !env.trim().isEmpty());
    }

    /**
     * Creates an editable non-secret override template in %LOCALAPPDATA%\UniversityPortal\config\portal.properties
     * when running in Production mode so IT admins can redirect data paths or API URLs without rebuilding.
     */
    public static void ensureExternalConfigTemplateIfProd() {
        if (!isProductionMode()) return;
        Path configFile = getExternalConfigFile();
        try {
            if (Files.exists(configFile)) return;
            Path parent = configFile.getParent();
            if (parent != null) Files.createDirectories(parent);
            String template =
                    "# University Portal - External Desktop Configuration Override\r\n"
                            + "# Edit values below to point this installation to a shared folder or remote server.\r\n"
                            + "# Never store database passwords or private API secrets in client-side properties.\r\n\r\n"
                            + "# Optional custom data folder (blank uses default %LOCALAPPDATA%\\UniversityPortal\\data)\r\n"
                            + "portal.data.dir=\r\n\r\n"
                            + "# Optional remote API base URL (example: https://portal-api.example.edu)\r\n"
                            + "portal.api.baseUrl=\r\n"
                            + "portal.api.healthPath=/actuator/health\r\n"
                            + "portal.api.connectTimeoutMs=3000\r\n";
            Files.write(configFile, template.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
        }
    }

    /**
     * Resolves the active data storage folder dynamically:
     * 1) -Dportal.data.dir system property
     * 2) UNIVERSITY_PORTAL_DATA_DIR environment variable
     * 3) portal.data.dir from active properties
     * 4) %LOCALAPPDATA%\UniversityPortal\data in Production, or relative "data" in Development.
     */
    public static String getDataDirectoryPath() {
        String sysProp = System.getProperty("portal.data.dir");
        if (sysProp != null && !sysProp.trim().isEmpty()) {
            return sysProp.trim();
        }
        String envDir = System.getenv("UNIVERSITY_PORTAL_DATA_DIR");
        if (envDir != null && !envDir.trim().isEmpty()) {
            return envDir.trim();
        }
        Properties props = loadProperties();
        String propDir = props.getProperty("portal.data.dir");
        if (propDir != null && !propDir.trim().isEmpty()) {
            return expandEnvPlaceholders(propDir.trim());
        }
        if (isProductionMode()) {
            return getUserAppRoot().resolve("data").toString();
        }
        return "data";
    }

    public static String getApiBaseUrl() {
        String sysProp = System.getProperty("portal.api.baseUrl");
        if (sysProp != null && !sysProp.trim().isEmpty()) {
            return sysProp.trim();
        }
        String envUrl = System.getenv("UNIVERSITY_PORTAL_API_URL");
        if (envUrl != null && !envUrl.trim().isEmpty()) {
            return envUrl.trim();
        }
        String val = loadProperties().getProperty("portal.api.baseUrl", "");
        return val != null ? val.trim() : "";
    }

    /**
     * Acquires an OS-enforced single-instance lock so two desktop windows cannot corrupt shared .dat files.
     * Released automatically on clean exit or OS crash.
     */
    public static boolean acquireSingleInstanceLock() {
        synchronized (LOCK_MONITOR) {
            if (instanceLock != null && instanceLock.isValid()) {
                return true;
            }
            Path lockFile = getLockFilePath();
            try {
                Path parent = lockFile.getParent();
                if (parent != null) Files.createDirectories(parent);
                lockChannel = FileChannel.open(
                        lockFile,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.WRITE
                );
                instanceLock = lockChannel.tryLock();
                if (instanceLock == null) {
                    closeChannelQuietly();
                    return false;
                }
                String marker = "pid=" + ProcessHandle.current().pid() + "\n";
                lockChannel.truncate(0);
                lockChannel.write(java.nio.ByteBuffer.wrap(marker.getBytes(StandardCharsets.UTF_8)));
                lockChannel.force(true);

                if (!shutdownHookRegistered) {
                    Runtime.getRuntime().addShutdownHook(new Thread(AppConfig::releaseSingleInstanceLock, "portal-lock-release"));
                    shutdownHookRegistered = true;
                }
                return true;
            } catch (OverlappingFileLockException e) {
                closeChannelQuietly();
                return false;
            } catch (IOException e) {
                closeChannelQuietly();
                return true;
            }
        }
    }

    public static void releaseSingleInstanceLock() {
        synchronized (LOCK_MONITOR) {
            if (instanceLock != null) {
                try {
                    if (instanceLock.isValid()) {
                        instanceLock.release();
                    }
                } catch (IOException ignored) {
                } finally {
                    instanceLock = null;
                }
            }
            closeChannelQuietly();
        }
    }

    private static Path getLockFilePath() {
        if (isProductionMode()) {
            return getUserAppRoot().resolve("portal.lock");
        }
        return Paths.get(getDataDirectoryPath(), ".portal.lock");
    }

    private static void closeChannelQuietly() {
        if (lockChannel != null) {
            try {
                lockChannel.close();
            } catch (IOException ignored) {
            } finally {
                lockChannel = null;
            }
        }
    }

    /**
     * Performs full startup verification: instance lock, external config template, writable storage,
     * and optional remote backend health check when configured.
     */
    public static ReadinessReport verifyReadiness() {
        if (!acquireSingleInstanceLock()) {
            return new ReadinessReport(
                    false,
                    true,
                    APP_NAME + " Already Running",
                    APP_NAME + " is already open on this computer.\n\n"
                            + "Please check your Windows taskbar or switch to the existing window.",
                    getDataDirectoryPath(),
                    getApiBaseUrl()
            );
        }

        ensureExternalConfigTemplateIfProd();

        String dataDir = getDataDirectoryPath();
        Path dataPath = Paths.get(dataDir);
        try {
            Files.createDirectories(dataPath);
            Path probe = Files.createTempFile(dataPath, ".portal-write-check-", ".tmp");
            try (OutputStream os = Files.newOutputStream(probe)) {
                os.write('1');
            }
            Files.deleteIfExists(probe);
        } catch (Exception ex) {
            releaseSingleInstanceLock();
            return new ReadinessReport(
                    false,
                    false,
                    "Storage Location Not Writable",
                    "Unable to access or write to the portal data directory:\n" + dataPath.toAbsolutePath()
                            + "\n\nReason: " + ex.getMessage(),
                    dataDir,
                    getApiBaseUrl()
            );
        }

        String apiBaseUrl = getApiBaseUrl();
        if (!apiBaseUrl.isEmpty()) {
            Properties props = loadProperties();
            String healthPath = props.getProperty("portal.api.healthPath", "/actuator/health");
            int timeoutMs = 3000;
            try {
                timeoutMs = Integer.parseInt(props.getProperty("portal.api.connectTimeoutMs", "3000").trim());
            } catch (NumberFormatException ignored) {
            }
            String fullUrl = normalizeJoinUrl(apiBaseUrl, healthPath);
            try {
                HttpURLConnection conn = (HttpURLConnection) URI.create(fullUrl).toURL().openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(timeoutMs);
                conn.setReadTimeout(timeoutMs);
                int status = conn.getResponseCode();
                conn.disconnect();
                if (status >= 500 || status <= 0) {
                    releaseSingleInstanceLock();
                    return new ReadinessReport(
                            false,
                            false,
                            "Server Unavailable",
                            "The configured University Portal backend responded with HTTP " + status + ":\n"
                                    + fullUrl + "\n\nPlease verify the server is healthy or click Retry.",
                            dataDir,
                            apiBaseUrl
                    );
                }
            } catch (Exception ex) {
                releaseSingleInstanceLock();
                return new ReadinessReport(
                        false,
                        false,
                        "Unable to Reach Server",
                        "Could not connect to the University Portal backend service:\n" + fullUrl
                                + "\n\nCheck your network/VPN connection or verify "
                                + getExternalConfigFile() + ".\n\nDetails: " + ex.getMessage(),
                        dataDir,
                        apiBaseUrl
                );
            }
        }

        return new ReadinessReport(true, false, null, "Ready", dataDir, apiBaseUrl);
    }

    private static String normalizeJoinUrl(String base, String path) {
        String cleanBase = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        String cleanPath = (path == null || path.trim().isEmpty())
                ? ""
                : (path.startsWith("/") ? path : "/" + path);
        return cleanBase + cleanPath;
    }

    private static String expandEnvPlaceholders(String raw) {
        String out = raw;
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null) {
            out = out.replace("%LOCALAPPDATA%", localAppData);
        }
        String userHome = System.getProperty("user.home");
        if (userHome != null) {
            out = out.replace("%USERPROFILE%", userHome);
        }
        return out;
    }
}
