package com.photon.webautomation.core.config;

/**
 * A TYPED VIEW over the property bag.
 *
 * WHY THIS EXISTS: cfg.explicitTimeout() cannot be misspelled; get("timeout.explict")
 * can, and would return null in the middle of a 40 minute regression run. Typed
 * accessors turn a config typo into a compile error or a single startup failure.
 *
 * (If you prefer a library: the Owner project - org.aeonbits.owner - generates
 * exactly this from an annotated interface. This hand-rolled version keeps the
 * dependency count down and is easier to explain in an interview.)
 */
public class FrameworkConfig {

    private final ConfigManager cm;

    FrameworkConfig(ConfigManager cm) {
        this.cm = cm;
    }

    // ---------- environment ----------
    public String env()               { return cm.get("env", "qa"); }
    public String baseUrl()           { return cm.get("base.url"); }

    // ---------- browser ----------
    public String browser()           { return cm.get("browser", "chrome"); }
    public boolean headless()         { return cm.getBoolean("headless", false); }
    public String executionMode()     { return cm.get("execution.mode", "local"); }
    public boolean isRemote()         { return "remote".equalsIgnoreCase(executionMode()); }
    public String gridUrl()           { return cm.get("grid.url", "http://localhost:4444/wd/hub"); }
    public String downloadDir()       { return cm.get("download.dir", System.getProperty("java.io.tmpdir")); }

    // ---------- timeouts ----------
    public int explicitTimeout()      { return cm.getInt("timeout.explicit", 15); }
    public int pageLoadTimeout()      { return cm.getInt("timeout.pageload", 30); }
    public int pollingMillis()        { return cm.getInt("timeout.polling.ms", 300); }

    // ---------- test users ----------
    public String testUser()          { return cm.get("test.user.name"); }
    /** Resolves from the TEST_USER_PASSWORD environment variable before any file. */
    public String testUserPassword()  { return cm.get("test.user.password"); }

    // ---------- execution ----------
    public int retryCount()           { return cm.getInt("retry.count", 0); }
    public boolean screenshotOnFail() { return cm.getBoolean("screenshot.on.failure", true); }
    public boolean screenshotOnStep() { return cm.getBoolean("screenshot.on.step", false); }
}
