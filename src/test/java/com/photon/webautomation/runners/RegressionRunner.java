package com.photon.webautomation.runners;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.DataProvider;

/**
 * Runs on merge to main, in parallel.
 *
 * Two things worth pointing out about this class:
 *
 * 1. `glue` must point at the PACKAGE ROOTS for BOTH step definitions AND hooks.
 *    A hooks package left out of glue is the single most common cause of
 *    "step undefined" / "driver not initialised" confusion.
 *
 * 2. The overridden @DataProvider(parallel = true) is the ONE LINE that enables
 *    scenario-level parallelism. Without it, thread-count in testng.xml does
 *    nothing, because Cucumber feeds every scenario through one data provider.
 *
 * `tags` here is only a DEFAULT: -Dcucumber.filter.tags=... on the command line
 * overrides it, which is how one runner class serves every pipeline stage.
 */
@CucumberOptions(
        features = "src/test/resources/features",
        glue = {"com.photon.webautomation.stepdefinitions", "com.photon.webautomation.hooks"},
        tags = "@regression and not @wip",
        plugin = {
                "pretty",
                "html:target/cucumber-reports/report.html",
                "json:target/cucumber-reports/cucumber.json",
                "rerun:target/rerun.txt",
                "timeline:target/cucumber-reports/timeline",
                "io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"
        },
        monochrome = true,
        publish = false
)
public class RegressionRunner extends AbstractTestNGCucumberTests {

    @Override
    @DataProvider(parallel = true)
    public Object[][] scenarios() {
        return super.scenarios();
    }
}
