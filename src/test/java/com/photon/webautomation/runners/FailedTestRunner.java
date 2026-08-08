package com.photon.webautomation.runners;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;

/**
 * Re-runs ONLY the scenarios listed in target/rerun.txt, which the `rerun:` plugin
 * writes on the previous run.
 *
 * Practical value: when a 40-minute regression fails on an environment blip at
 * minute 35, you re-run four scenarios in ninety seconds instead of the whole
 * suite. Deliberately serial - a rerun is usually investigating flakiness, and
 * parallelism is a variable you want removed while you do that.
 */
@CucumberOptions(
        features = "@target/rerun.txt",
        glue = {"com.photon.webautomation.stepdefinitions", "com.photon.webautomation.hooks"},
        plugin = {
                "pretty",
                "html:target/cucumber-reports/rerun.html",
                "io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"
        },
        monochrome = true
)
public class FailedTestRunner extends AbstractTestNGCucumberTests {
}
