package com.photon.webautomation.core.context;

import com.photon.webautomation.constants.ContextKey;
import com.photon.webautomation.core.config.ConfigManager;
import com.photon.webautomation.core.config.FrameworkConfig;

/**
 * THE DEPENDENCY INJECTION ROOT.
 *
 * PicoContainer (via cucumber-picocontainer) instantiates this ONCE PER SCENARIO
 * and injects the SAME instance into every step-definition class that declares it
 * as a constructor parameter. That single fact gives us:
 *
 *   - state sharing between step classes with no static field anywhere
 *   - automatic isolation between parallel scenarios
 *   - nothing to reset in @After - the whole graph is garbage after the scenario
 *
 * This is the answer to "how do you share data between step definitions?".
 * The wrong answers: static variables (kills parallelism), a singleton map keyed
 * by thread (re-implements ThreadLocal badly and leaks on pooled threads), or a
 * BaseSteps superclass with protected fields (inheritance for state sharing).
 *
 * PageObjectManager is LAZY on purpose. PicoContainer builds this object BEFORE
 * the @Before hook runs - because the hook class also takes TestContext as a
 * constructor parameter - and at that moment no WebDriver exists yet.
 */
public class TestContext {

    private final ScenarioContext scenario = new ScenarioContext();
    private final FrameworkConfig config = ConfigManager.config();

    private PageObjectManager pages;

    public ScenarioContext scenario() {
        return scenario;
    }

    public FrameworkConfig config() {
        return config;
    }

    public PageObjectManager pages() {
        return pages == null ? (pages = new PageObjectManager()) : pages;
    }

    // --- sugar so step definitions read cleanly ---
    public void set(ContextKey key, Object value) {
        scenario.set(key, value);
    }

    public <T> T get(ContextKey key, Class<T> type) {
        return scenario.get(key, type);
    }
}
