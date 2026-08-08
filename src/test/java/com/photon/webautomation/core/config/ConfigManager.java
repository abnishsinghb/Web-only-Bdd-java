package com.photon.webautomation.core.config;

import com.photon.webautomation.core.exceptions.FrameworkException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * SINGLETON. Loads configuration exactly once per JVM and resolves every lookup
 * through a DEFINED PRECEDENCE ORDER:
 *
 *      1. -D system property        (highest - how CI overrides anything)
 *      2. OS environment variable   (how secrets arrive, e.g. DB_PASSWORD)
 *      3. <env>.properties          (qa.properties / uat.properties)
 *      4. config.properties         (committed defaults)
 *
 * That order is the whole point. It means:
 *   mvn test -Pqa -Dbrowser=firefox -Dheadless=true
 * works without editing a single committed file, and a secret never has to
 * exist on disk.
 *
 * Thread safety: the holder idiom gives lazy, class-loader-guaranteed
 * single initialisation with no synchronized block on the hot path.
 */
public final class ConfigManager {

    private static final Logger LOG = LogManager.getLogger(ConfigManager.class);
    private static final String DEFAULT_ENV = "qa";

    private final Properties merged = new Properties();
    private final FrameworkConfig config;

    private ConfigManager() {
        String env = resolveEnv();
        load("config/config.properties", true);
        load("config/" + env + ".properties", true);
        merged.setProperty("env", env);
        this.config = new FrameworkConfig(this);
        LOG.info("Configuration loaded for env='{}'", env);
    }

    private static final class Holder {
        private static final ConfigManager INSTANCE = new ConfigManager();
    }

    public static ConfigManager getInstance() {
        return Holder.INSTANCE;
    }

    /** Convenience accessor - the typed view is what the rest of the code uses. */
    public static FrameworkConfig config() {
        return getInstance().config;
    }

    private static String resolveEnv() {
        String env = System.getProperty("env");
        if (isBlank(env)) {
            env = System.getenv("ENV");
        }
        return isBlank(env) ? DEFAULT_ENV : env.trim().toLowerCase();
    }

    private void load(String classpathResource, boolean required) {
        try (InputStream in = Thread.currentThread().getContextClassLoader()
                .getResourceAsStream(classpathResource)) {
            if (in == null) {
                if (required) {
                    throw new FrameworkException("Config file not found on classpath: " + classpathResource);
                }
                return;
            }
            Properties p = new Properties();
            p.load(in);
            merged.putAll(p);   // later files override earlier ones
        } catch (IOException e) {
            throw new FrameworkException("Failed to read config file: " + classpathResource, e);
        }
    }

    /**
     * @throws FrameworkException if the key is absent everywhere - fail fast at
     *         startup with the key name, instead of returning null and blowing up
     *         thirty steps into a scenario.
     */
    public String get(String key) {
        String value = resolve(key);
        if (value == null) {
            throw new FrameworkException("Missing configuration key '" + key
                    + "'. Checked: -D property, env var, <env>.properties, config.properties");
        }
        return value;
    }

    public String get(String key, String defaultValue) {
        String value = resolve(key);
        return value == null ? defaultValue : value;
    }

    public int getInt(String key, int defaultValue) {
        String value = resolve(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new FrameworkException("Config key '" + key + "' is not an integer: " + value, e);
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String value = resolve(key);
        return value == null ? defaultValue : Boolean.parseBoolean(value.trim());
    }

    private String resolve(String key) {
        String sys = System.getProperty(key);
        if (!isBlank(sys)) {
            return sys;
        }
        // browser -> BROWSER, db.password -> DB_PASSWORD
        String envVar = System.getenv(key.toUpperCase().replace('.', '_'));
        if (!isBlank(envVar)) {
            return envVar;
        }
        String fromFile = merged.getProperty(key);
        return isBlank(fromFile) ? null : fromFile.trim();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
