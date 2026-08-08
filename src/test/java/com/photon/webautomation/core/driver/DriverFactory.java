package com.photon.webautomation.core.driver;

import com.photon.webautomation.core.config.ConfigManager;
import com.photon.webautomation.core.config.FrameworkConfig;
import com.photon.webautomation.core.exceptions.FrameworkException;
import com.photon.webautomation.core.listeners.WebDriverEventListener;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.safari.SafariDriver;
import org.openqa.selenium.support.events.EventFiringDecorator;

import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * FACTORY PATTERN.
 *
 * The one place that knows how to build a browser session. Everything above it
 * asks for "a driver" and is unaware whether it got a local Chrome, a headless
 * Chrome in a container, or a RemoteWebDriver on a Selenium Grid.
 *
 * That indirection is what lets the identical suite run on a laptop and on CI
 * with a single property change: -Dexecution.mode=remote
 *
 * Driver binaries: Selenium Manager (built into Selenium 4.6+) resolves them.
 * No WebDriverManager dependency, no binaries in the repo, no version drift.
 */
public final class DriverFactory {

    private static final Logger LOG = LogManager.getLogger(DriverFactory.class);

    private DriverFactory() {
    }

    public static WebDriver create() {
        FrameworkConfig cfg = ConfigManager.config();
        BrowserType browser = BrowserType.from(cfg.browser());

        WebDriver driver = cfg.isRemote()
                ? buildRemote(browser, cfg)
                : buildLocal(browser, cfg);

        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(cfg.pageLoadTimeout()));
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(cfg.pageLoadTimeout()));
        // NOTE: implicit wait is deliberately NOT set.
        // Mixing implicit and explicit waits produces unpredictable compound
        // timeouts - a well known Selenium trap. All waiting goes through WaitUtils.
        driver.manage().window().maximize();

        LOG.info("Created {} driver | mode={} | headless={}",
                browser, cfg.executionMode(), cfg.headless());

        // DECORATOR PATTERN: every click / navigation / input is logged automatically,
        // so a failure report reconstructs the whole session with zero log lines in tests.
        return new EventFiringDecorator<>(new WebDriverEventListener()).decorate(driver);
    }

    private static WebDriver buildLocal(BrowserType browser, FrameworkConfig cfg) {
        return switch (browser) {
            case CHROME  -> new ChromeDriver(chromeOptions(cfg));
            case FIREFOX -> new FirefoxDriver(firefoxOptions(cfg));
            case EDGE    -> new EdgeDriver(edgeOptions(cfg));
            case SAFARI  -> new SafariDriver();
        };
    }

    private static WebDriver buildRemote(BrowserType browser, FrameworkConfig cfg) {
        MutableCapabilities caps = switch (browser) {
            case CHROME  -> chromeOptions(cfg);
            case FIREFOX -> firefoxOptions(cfg);
            case EDGE    -> edgeOptions(cfg);
            case SAFARI  -> new MutableCapabilities();
        };
        try {
            return new RemoteWebDriver(new URL(cfg.gridUrl()), caps);
        } catch (MalformedURLException e) {
            throw new FrameworkException("Invalid grid.url: " + cfg.gridUrl(), e);
        }
    }

    private static ChromeOptions chromeOptions(FrameworkConfig cfg) {
        ChromeOptions options = new ChromeOptions();
        if (cfg.headless()) {
            options.addArguments("--headless=new", "--window-size=1920,1080");
        }
        options.addArguments(
                "--no-sandbox",                       // required inside containers
                "--disable-dev-shm-usage",            // avoids /dev/shm crashes on CI
                "--disable-gpu",
                "--remote-allow-origins=*",
                "--disable-notifications",
                "--disable-popup-blocking",
                "--incognito");                       // clean profile per scenario

        Map<String, Object> prefs = new HashMap<>();
        prefs.put("credentials_enable_service", false);
        prefs.put("profile.password_manager_enabled", false);
        prefs.put("download.default_directory", cfg.downloadDir());
        options.setExperimentalOption("prefs", prefs);
        options.setExperimentalOption("excludeSwitches", new String[]{"enable-automation"});
        return options;
    }

    private static FirefoxOptions firefoxOptions(FrameworkConfig cfg) {
        FirefoxOptions options = new FirefoxOptions();
        if (cfg.headless()) {
            options.addArguments("-headless");
        }
        options.addPreference("dom.webnotifications.enabled", false);
        options.addPreference("browser.download.dir", cfg.downloadDir());
        return options;
    }

    private static EdgeOptions edgeOptions(FrameworkConfig cfg) {
        EdgeOptions options = new EdgeOptions();
        if (cfg.headless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--no-sandbox", "--disable-dev-shm-usage");
        return options;
    }
}
